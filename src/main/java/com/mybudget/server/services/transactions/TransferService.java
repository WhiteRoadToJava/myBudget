package com.mybudget.server.services.transactions;

import com.mybudget.server.dto.transfer.TransferRequest;
import com.mybudget.server.dto.transfer.TransferResponse;
import com.mybudget.server.exeptions.ResourceNotFoundException;
import com.mybudget.server.modules.Account;
import com.mybudget.server.modules.Transfer;
import com.mybudget.server.modules.User;
import com.mybudget.server.modules.enums.CashFlow;
import com.mybudget.server.modules.enums.FeeDirection;
import com.mybudget.server.repositories.AccountRepository;
import com.mybudget.server.repositories.TransferRepository;
import com.mybudget.server.services.UploadServer;
import com.mybudget.server.services.account.AccountBalances;
import com.mybudget.server.services.account.AccountService;
import com.mybudget.server.services.exchange.ExchangeRateService;
import com.mybudget.server.services.project.ProjectService;
import com.mybudget.server.util.UserUtils;
import com.mybudget.server.util.images.ImageFiles;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;

@Service
@RequiredArgsConstructor
public class TransferService {
    private final AccountRepository accountRepository;
    private final UserUtils userUtils;
    private final TransferRepository transferRepository;
    private final AccountService accountService;
    private final ReferenceNumbers referenceNumbers;
    private final ExchangeRateService exchangeRateService;
    private final ProjectService projectService;
    private final UploadServer uploadServer;

    public TransferResponse executeTransfer(TransferRequest request) {
        return create(request, userUtils.getCurrentAuthenticatedUser(), true);
    }

    // used by the schedules, which run without a logged-in user
    public TransferResponse executeTransfer(TransferRequest request, User user) {
        return create(request, user, false);
    }

    public TransferResponse updateTransfer(String transferId, TransferRequest request) {
        User user = userUtils.getCurrentAuthenticatedUser();
        Transfer transfer = findOwnedTransfer(transferId, user);
        Cancellation.ensureActive(transfer.getCancelled(), "transfer");
        TransactionDates.ensureNtFuture(request.getCreatedAt());
        // what the transfer did before the change, so it can be undone exactly
        List<TransferEffects.Effect> before = TransferEffects.of(transfer);
        String oldImage = ImageFiles.filenameOf(transfer.getImage());
        fill(transfer, request, user);
        if (request.getCreatedAt() != null) {
            transfer.setCreatedAt(request.getCreatedAt());
        }
        List<TransferEffects.Effect> after = TransferEffects.of(transfer);

        apply(before, -1);
        apply(after, +1);
        Transfer saved;
        try {
            saved = transferRepository.save(transfer);
        } catch (RuntimeException e) {
            apply(after, -1);
            apply(before, +1);
            throw e;
        }
        rememberRate(saved, user);
        // the photo that was taken off or replaced leaves the server
        uploadServer.forget(ImageFiles.replaced(oldImage, saved.getImage()));
        return mapToTransferResponse(saved);
    }

    public TransferResponse getTransferById(String transferId) {
        User currentUser = userUtils.getCurrentAuthenticatedUser();
        return mapToTransferResponse(findOwnedTransfer(transferId, currentUser));
    }

    public String deleteTransfer(String transferId) {
        User currentUser = userUtils.getCurrentAuthenticatedUser();
        Transfer transfer = findOwnedTransfer(transferId, currentUser);
        List<TransferEffects.Effect> effects = Cancellation.isCancelled(transfer.getCancelled())
                ? List.of()
                : TransferEffects.of(transfer);

        apply(effects, -1);
        try {
            transferRepository.delete(transfer);
        } catch (RuntimeException e) {
            apply(effects, +1);
            throw e;
        }
        uploadServer.forget(ImageFiles.filenameOf(transfer.getImage()));
        return "Transfer deleted successfully";
    }

    public TransferResponse cancelTransfer(String transferId, String reason, LocalDateTime cancelledAt) {
        User authenticatedUser = userUtils.getCurrentAuthenticatedUser();
        Transfer transfer = findOwnedTransfer(transferId, authenticatedUser);
        Cancellation.ensureActive(transfer.getCancelled(), "transfer");
        LocalDateTime at = Cancellation.date(cancelledAt, transfer.getCreatedAt());
        List<TransferEffects.Effect> effects = TransferEffects.of(transfer);

        apply(effects, -1);
        transfer.setCancelled(true);
        transfer.setCancelledAt(at);
        transfer.setCancelReason(Cancellation.reason(reason));
        try {
            return mapToTransferResponse(transferRepository.save(transfer));
        } catch (RuntimeException e) {
            apply(effects, +1);
            throw e;
        }
    }

    public TransferResponse restoreTransfer(String transferId) {
        User authenticatedUser = userUtils.getCurrentAuthenticatedUser();
        Transfer transfer = findOwnedTransfer(transferId, authenticatedUser);
        Cancellation.ensureCancelled(transfer.getCancelled(), "transfer");
        List<TransferEffects.Effect> effects = TransferEffects.of(transfer);

        apply(effects, +1);
        transfer.setCancelled(null);
        transfer.setCancelledAt(null);
        transfer.setCancelReason(null);
        try {
            return mapToTransferResponse(transferRepository.save(transfer));
        } catch (RuntimeException e){
            apply(effects, -1);
            throw e;
        }
    }

    // ---------- create / fill ----------

    private TransferResponse create(TransferRequest request, User user, boolean rememberRate) {
        TransactionDates.ensureNtFuture(request.getCreatedAt());
        Transfer transfer = new Transfer();
        transfer.setUser(user);
        fill(transfer, request, user);
        transfer.setNumber(referenceNumbers.next(user));

        List<TransferEffects.Effect> effects = TransferEffects.of(transfer);
        apply(effects, +1);
        Transfer saved;
        try {
    saved = transferRepository.save(transfer);
        } catch (RuntimeException e) {
            apply(effects, -1);
            throw e;
        }
        if (request.getCreatedAt() != null){
            saved.setCreatedAt(request.getCreatedAt());
            saved = transferRepository.save(saved);
        }
        if (rememberRate){
            rememberRate(saved, user);
        }
        return mapToTransferResponse(saved);
    }

    private void rememberRate(Transfer transfer, User user){
        exchangeRateService.remember(user, transfer.getSourceCurrency(), transfer.getDestinationCurrency(),
                transfer.getExChangeRate(), transfer.getNumber());
    }

    // validates the request and copies it into the transfer; changes no balance
    private void fill(Transfer transfer, TransferRequest request, User user) {
        validate(request);
        Account source = findOwnedAccount(request.getSourceAccount(), user);
        Account destination = findOwnedAccount(request.getDestinationAccount(), user);
        // a currency of each account; none given = the account's first currency
        String sourceCurrency = AccountBalances.resolve(source, request.getSourceCurrency());
        String destinationCurrency = AccountBalances.resolve(destination, request.getDestinationCurrency());
        // the same account is fine in two currencies (an exchange), not twice the same pocket
        if (source.getId().equals(destination.getId()) && sourceCurrency.equals(destinationCurrency)) {
            throw new IllegalArgumentException("A transfer needs two different accounts or two different currencies");
        }

        transfer.setSourceAccount(source);
        transfer.setDestinationAccount(destination);
        transfer.setAmountSent(request.getAmountSent());
        transfer.setExChangeRate(request.getExChangeRate());
        transfer.setAmountReceived(amountReceived(request));
        transfer.setSourceCurrency(sourceCurrency);
        transfer.setDestinationCurrency(destinationCurrency);
        transfer.setCurrency(sourceCurrency);
        transfer.setDescription(request.getDescription());
        transfer.setImage(request.getImage());
        transfer.setProjectId(projectService.linkFor(request.getProjectId(), transfer.getProjectId(), user));
        transfer.setPartnerId(projectService.partnerFor(transfer.getProjectId(), request.getPartnerId(), user));
        transfer.setPartnerRole(ProjectService.roleFor(transfer.getPartnerId(), request.getPartnerRole()));


        double sendFee = feeValue(request.getSendFee());
        transfer.setSendFee(sendFee);
        transfer.setSendFeeDirection(direction(request.getSendFeeDirection()));
        Account sendFeeAccount = sendFee > 0 ? feeAccount(request.getSendFeeAccount(), source, user) : null;
        transfer.setSendFeeAccount(sendFeeAccount);
        transfer.setSendFeeCurrency(sendFeeAccount == null ? null
                : feeCurrency(sendFeeAccount, request.getSendFeeCurrency(), source, sourceCurrency));

        double receiveFee = feeValue(request.getReceiveFee());
        transfer.setReceiveFee(receiveFee);
        transfer.setReceiveFeeDirection(direction(request.getReceiveFeeDirection()));
        Account receiveFeeAccount = receiveFee > 0 ? feeAccount(request.getReceiveFeeAccount(), destination, user) : null;
        transfer.setReceiveFeeAccount(receiveFeeAccount);
        transfer.setReceiveFeeCurrency(receiveFeeAccount == null ? null
                : feeCurrency(receiveFeeAccount, request.getReceiveFeeCurrency(), destination, destinationCurrency));
    }

    private double amountReceived(TransferRequest request){
        double computed = round(request.getAmountSent() * request.getExChangeRate());
        Double given = request.getAmountReceived();
        double tolerance = 0.005 * request.getExChangeRate() + 0.01;
        if (given != null && given > 0 && Math.abs(given -computed) <= tolerance){
            return round(given);
        }
        return computed;
    }

    private void validate(TransferRequest request) {
        if (request.getAmountSent() == null || request.getAmountSent() <= 0) {
            throw new IllegalArgumentException("The amount sent must be greater than zero");
        }
        if (request.getExChangeRate() == null || request.getExChangeRate() <= 0) {
            throw new IllegalArgumentException("The exchange rate must be greater than zero");
        }
        if (request.getSendFee() != null && request.getSendFee() < 0
                || request.getReceiveFee() != null && request.getReceiveFee() < 0) {
            throw new IllegalArgumentException("A fee can not be negative");
        }
    }

    // a fee on its side's account is in that side's currency unless another one is chosen;
    // a fee on another account is in the chosen currency, or that account's first one
    private String feeCurrency(Account feeAccount, String requested, Account sideAccount, String sideCurrency) {
        boolean onSide = feeAccount.getId().equals(sideAccount.getId());
        if (onSide && (requested == null || requested.isBlank())) {
            return sideCurrency;
        }
        return AccountBalances.resolve(feeAccount, requested);
    }

    // the chosen account, or the account on the fee's side when none is chosen
    private Account feeAccount(Account requested, Account sideAccount, User user) {
        if (requested == null || requested.getId() == null || requested.getId().isBlank()) {
            return sideAccount;
        }
        return findOwnedAccount(requested, user);
    }

    private double feeValue(Double fee) {
        return fee == null ? 0.0 : round(fee);
    }

    private FeeDirection direction(FeeDirection direction) {
        return direction == null ? FeeDirection.CHARGE : direction;
    }

    // sign +1 applies the effects, -1 undoes them; each account is read fresh
    private void apply(List<TransferEffects.Effect> effects, int sign) {
        for (TransferEffects.Effect effect : effects) {
            accountRepository.findById(effect.account().getId())
                    .ifPresent(account -> accountService.applyCashFlow(account, effect.currency(), CashFlow.IN, sign * effect.amount()));
        }
    }

    private double round(double value) {
        return Math.round(value * 100.0) / 100.0;
    }

    // ---------- mapping and lookups ----------

    private TransferResponse mapToTransferResponse(Transfer transfer) {
        return new TransferResponse(
                transfer.getId(),
                transfer.getSourceAccount(),
                transfer.getDestinationAccount(),
                transfer.getAmountSent(),
                transfer.getExChangeRate(),
                transfer.getAmountReceived(),
                transfer.getDescription(),
                transfer.getCreatedAt(),
                transfer.getImage(),
                transfer.getSendFee(),
                transfer.getSendFeeDirection(),
                transfer.getSendFeeAccount(),
                transfer.getReceiveFee(),
                transfer.getReceiveFeeDirection(),
                transfer.getReceiveFeeAccount(),
                TransferEffects.sourceCurrency(transfer),
                TransferEffects.destinationCurrency(transfer),
                TransferEffects.sendFeeCurrency(transfer),
                TransferEffects.receiveFeeCurrency(transfer),
                transfer.getProjectId(),
                transfer.getPartnerId(),
                transfer.getPartnerRole() == null ? null : transfer.getPartnerRole().name()
        );
    }

    private Account findOwnedAccount(Account requested, User user) {
        if (requested == null || requested.getId() == null || user == null) {
            throw new ResourceNotFoundException("Account not found");
        }
        Account account = accountRepository.findByIdAndUser(requested.getId(), user);
        if (account == null) {
            throw new ResourceNotFoundException("Account not found");
        }
        return account;
    }

    private Transfer findOwnedTransfer(String transferId, User user) {
        Transfer transfer = transferRepository.findById(transferId)
                .orElseThrow(() -> new ResourceNotFoundException("Transfer not found"));
        if (transfer.getUser() == null || !transfer.getUser().getId().equals(user.getId())) {
            throw new ResourceNotFoundException("Transfer not found");
        }
        return transfer;
    }
}
