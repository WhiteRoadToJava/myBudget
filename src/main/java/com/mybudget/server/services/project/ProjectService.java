package com.mybudget.server.services.project;

import com.mybudget.server.dto.project.ClientRequest;
import com.mybudget.server.dto.project.ClientBalance;
import com.mybudget.server.dto.project.ItemRequest;
import com.mybudget.server.dto.project.ItemStock;
import com.mybudget.server.dto.project.PartnerRequest;
import com.mybudget.server.dto.project.ProjectRequest;
import com.mybudget.server.dto.project.ProjectResponse;
import com.mybudget.server.dto.project.ProjectTotal;
import com.mybudget.server.dto.project.WorkerRequest;
import com.mybudget.server.exeptions.ConflictException;
import com.mybudget.server.exeptions.ResourceNotFoundException;
import com.mybudget.server.modules.*;
import com.mybudget.server.modules.project.*;
import com.mybudget.server.modules.enums.PartnerRole;
import com.mybudget.server.modules.enums.ProjectStatus;
import com.mybudget.server.repositories.*;
import com.mybudget.server.services.currency.CurrencyCatalog;
import com.mybudget.server.services.transactions.TransferEffects;
import com.mybudget.server.util.Quotas;
import com.mybudget.server.util.UserUtils;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class ProjectService {
    private final ProjectRepository projectRepository;
    private final IncomseRepository incomseRepository;
    private final ExpenseRepository expenseRepository;
    private final TransferRepository transferRepository;
    private final CurrencyCatalog currencyCatalog;
    private final UserUtils userUtils;
    private final AccountRepository accountRepository;
    private final ProjectSaleRepository saleRepository;
    private final ProjectSettlementRepository settlementRepository;
    private final ProjectAttendanceRepository attendanceRepository;
    private final WorkerInviteRepository inviteRepository;
    private final ProjectMessageRepository messageRepository;

    // ---------- read ----------

    // all projects, newest first, with their numbers (one query per collection, not per project)
    public List<ProjectResponse> list() {
        User user = userUtils.getCurrentAuthenticatedUser();
        Map<String, Linked> linked = new HashMap<>();
        incomseRepository.findAllByUserAndProjectIdIsNotNull(user)
                .forEach(i -> linked.computeIfAbsent(i.getProjectId(), k -> new Linked()).add(i));
        expenseRepository.findAllByUserAndProjectIdIsNotNull(user)
                .forEach(e -> linked.computeIfAbsent(e.getProjectId(), k -> new Linked()).add(e));
        transferRepository.findAllByUserAndProjectIdIsNotNull(user)
                .forEach(t -> linked.computeIfAbsent(t.getProjectId(), k -> new Linked()).add(t));
        saleRepository.findByUser(user)
                .forEach(s -> linked.computeIfAbsent(s.getProjectId(), k -> new Linked()).add(s));
        settlementRepository.findByUser(user)
                .forEach(s -> linked.computeIfAbsent(s.getProjectId(), k -> new Linked()).add(s));
        return projectRepository.findByUserOrderByCreatedAtDesc(user).stream()
                .map(p -> toResponse(p, linked.getOrDefault(p.getId(), new Linked())))
                .toList();
    }

    public ProjectResponse get(String id) {
        User user = userUtils.getCurrentAuthenticatedUser();
        return toResponse(owned(id, user), linkedTo(id, user));
    }

    // ---------- write ----------

    public ProjectResponse create(ProjectRequest request) {
        User user = userUtils.getCurrentAuthenticatedUser();
        Quotas.check(user, "projects", projectRepository.countByUser(user));
        Project project = new Project();
        project.setUser(user);
        project.setStatus(ProjectStatus.ACTIVE);
        fill(project, request);
        return toResponse(projectRepository.save(project), new Linked());
    }

    public ProjectResponse update(String id, ProjectRequest request) {
        User user = userUtils.getCurrentAuthenticatedUser();
        Project project = owned(id, user);
        fill(project, request);
        return toResponse(projectRepository.save(project), linkedTo(id, user));
    }

    // closed: its numbers stay, nothing new can be linked to it
    public ProjectResponse close(String id) {
        return setStatus(id, ProjectStatus.CLOSED);
    }

    public ProjectResponse reopen(String id) {
        return setStatus(id, ProjectStatus.ACTIVE);
    }

    // only an empty project: one with transactions is closed instead, so no number is lost
    public void delete(String id) {
        User user = userUtils.getCurrentAuthenticatedUser();
        Project project = owned(id, user);
        Linked linked = linkedTo(id, user);
        if (linked.rows > 0 || !linked.sold.isEmpty()) {
            throw new ConflictException("The project has transactions: close it instead");
        }
        // the days of its workers go with it (they move no money)
        attendanceRepository.deleteByUserAndProjectId(user, id);
        inviteRepository.deleteByUserAndProjectId(user, id);
        messageRepository.deleteByUserAndProjectId(user, id);
        projectRepository.delete(project);
    }

    // ---------- linking a transaction ----------

    // The project id to store on an income, expense or transfer.
    // requested: what the form sent ("" or null = no project); current: what the row has now.
    // Keeping the current link is always fine; a new link needs an open project of this user.
    public String linkFor(String requested, String current, User user) {
        if (requested == null || requested.isBlank()) return null;
        String id = requested.trim();
        if (id.equals(current)) return id;
        Project project = projectRepository.findByIdAndUser(id, user)
                .orElseThrow(() -> new IllegalArgumentException("Unknown project"));
        if (project.getStatus() == ProjectStatus.CLOSED) {
            throw new IllegalArgumentException("The project is closed");
        }
        return id;
    }

    // ---------- partners ----------

    // the whole partners list at once (shares add up to 100). A partner who has transactions
    // in the project cannot be removed: his money would be lost from the numbers.
    public ProjectResponse updatePartners(String id, List<PartnerRequest> requested) {
        User user = userUtils.getCurrentAuthenticatedUser();
        Project project = owned(id, user);
        List<ProjectPartner> partners = ProjectPartners.clean(requested);
        for (ProjectPartner partner : partners) {
            if (partner.getAccountId() != null && !ownsAccount(partner.getAccountId(), user)) {
                throw new IllegalArgumentException("Unknown account");
            }
        }
        Linked linked = linkedTo(id, user);
        Set<String> kept = partners.stream().map(ProjectPartner::getId).collect(Collectors.toSet());
        for (String used : linked.partnerIds) {
            if (!kept.contains(used)) {
                throw new ConflictException("A partner with transactions cannot be removed");
            }
        }
        project.setPartners(partners);
        return toResponse(projectRepository.save(project), linked);
    }

    // The partner id to store on a row: one of the project's partners, or null.
    public String partnerFor(String projectId, String requested, User user) {
        if (requested == null || requested.isBlank()) return null;
        if (projectId == null) throw new IllegalArgumentException("A partner needs a project");
        String id = requested.trim();
        Project project = owned(projectId, user);
        boolean known = project.getPartners() != null
                && project.getPartners().stream().anyMatch(p -> id.equals(p.getId()));
        if (!known) throw new IllegalArgumentException("Unknown partner");
        return id;
    }

    // a transfer with a partner says what it is: CAPITAL or DISTRIBUTION
    public static PartnerRole roleFor(String partnerId, String role) {
        if (partnerId == null) return null;
        if (role == null || role.isBlank()) throw new IllegalArgumentException("Capital or distribution?");
        try {
            return PartnerRole.valueOf(role.trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException e) {
            throw new IllegalArgumentException("Unknown partner role: " + role);
        }
    }

    // ---------- clients, items and payments ----------

    // the whole clients list at once; a client with sales or payments cannot be removed
    public ProjectResponse updateClients(String id, List<ClientRequest> requested) {
        User user = userUtils.getCurrentAuthenticatedUser();
        Project project = owned(id, user);
        List<ProjectClient> clients = ProjectLists.clients(requested);
        Linked linked = linkedTo(id, user);
        Set<String> kept = clients.stream().map(ProjectClient::getId).collect(Collectors.toSet());
        for (String used : linked.clientIds) {
            if (!kept.contains(used)) {
                throw new ConflictException("A client with sales or payments cannot be removed");
            }
        }
        // the app does not send remindedAt: keep it from the saved list
        Map<String, ProjectClient> before = project.getClients() == null ? Map.of()
                : project.getClients().stream().collect(Collectors.toMap(ProjectClient::getId, c -> c, (a, b) -> a));
        clients.forEach(c -> {
            ProjectClient old = before.get(c.getId());
            if (old != null) c.setRemindedAt(old.getRemindedAt());
        });
        project.setClients(clients);
        return toResponse(projectRepository.save(project), linked);
    }

    // the user sent the client a reminder (the app opened WhatsApp with it)
    public ProjectResponse markReminded(String id, String clientId) {
        User user = userUtils.getCurrentAuthenticatedUser();
        Project project = owned(id, user);
        ProjectClient client = project.getClients() == null ? null : project.getClients().stream()
                .filter(c -> c.getId().equals(clientId)).findFirst().orElse(null);
        if (client == null) throw new ResourceNotFoundException("Client not found");
        client.setRemindedAt(java.time.LocalDateTime.now());
        return toResponse(projectRepository.save(project), linkedTo(id, user));
    }

    // what each client of a project owes, for the daily reminders (no signed-in user there)
    public List<ClientBalance> clientBalances(Project project) {
        Linked linked = linkedTo(project.getId(), project.getUser());
        return ClientBalances.of(project.getClients(), linked.sold, linked.paid);
    }

    // the whole items list at once; an item used by a sale line or a purchase cannot be removed
    public ProjectResponse updateItems(String id, List<ItemRequest> requested) {
        User user = userUtils.getCurrentAuthenticatedUser();
        Project project = owned(id, user);
        List<ProjectItem> items = ProjectLists.items(requested);
        items.forEach(i -> i.setCurrency(currencyCatalog.requireEnabled(i.getCurrency())));
        Linked linked = linkedTo(id, user);
        Set<String> kept = items.stream().map(ProjectItem::getId).collect(Collectors.toSet());
        for (String used : linked.itemIds) {
            if (!kept.contains(used)) {
                throw new ConflictException("An item with sales or purchases cannot be removed");
            }
        }
        project.setItems(items);
        return toResponse(projectRepository.save(project), linked);
    }

    // The client id to store on an income: one of the project's clients, or null.
    public String clientFor(String projectId, String requested, User user) {
        if (requested == null || requested.isBlank()) return null;
        if (projectId == null) throw new IllegalArgumentException("A client needs a project");
        String id = requested.trim();
        Project project = owned(projectId, user);
        boolean known = project.getClients() != null
                && project.getClients().stream().anyMatch(c -> id.equals(c.getId()));
        if (!known) throw new IllegalArgumentException("Unknown client");
        return id;
    }

    // how much of the client's debt a payment settles; no client = nothing
    public record Settled(Double amount, String currency) {
    }

    // empty = the payment's own amount and currency (the usual case)
    public Settled settledFor(String clientId, Double requestedAmount, String requestedCurrency,
                              double amount, String currency) {
        if (clientId == null) return new Settled(null, null);
        boolean sameCurrency = requestedCurrency == null || requestedCurrency.isBlank()
                || requestedCurrency.trim().equalsIgnoreCase(currency);
        if (sameCurrency) {
            // in the same currency the payment settles exactly its amount
            return new Settled(amount, currency);
        }
        if (requestedAmount == null || requestedAmount.isNaN() || requestedAmount.isInfinite() || requestedAmount <= 0) {
            throw new IllegalArgumentException("How much of the debt does this payment settle?");
        }
        return new Settled(Math.round(requestedAmount * 100.0) / 100.0, currencyCatalog.requireEnabled(requestedCurrency));
    }

    // ---------- workers ----------

    // the whole workers list at once; a worker with days or payments cannot be removed
    // (he can be ended with an end date instead)
    public ProjectResponse updateWorkers(String id, List<WorkerRequest> requested) {
        User user = userUtils.getCurrentAuthenticatedUser();
        Project project = owned(id, user);
        List<ProjectWorker> workers = WorkerRules.workers(requested);
        workers.forEach(w -> w.setCurrency(currencyCatalog.requireEnabled(w.getCurrency())));
        Linked linked = linkedTo(id, user);
        Set<String> kept = workers.stream().map(ProjectWorker::getId).collect(Collectors.toSet());
        for (String used : linked.workerIds) {
            if (!kept.contains(used)) {
                throw new ConflictException("A worker with days or payments cannot be removed: give him an end date");
            }
        }
        // the form does not carry the app account of a worker: keep it
        Map<String, ProjectWorker> before = (project.getWorkers() == null ? List.<ProjectWorker>of() : project.getWorkers())
                .stream().collect(Collectors.toMap(ProjectWorker::getId, w -> w, (a, b) -> a));
        workers.forEach(w -> {
            ProjectWorker old = before.get(w.getId());
            if (old != null) {
                w.setUserId(old.getUserId());
                w.setLinkedAt(old.getLinkedAt());
            }
        });
        project.setWorkers(workers);
        return toResponse(projectRepository.save(project), linked);
    }

    // the worker on an expense and how much of his wage it settles (in his currency)
    public record WorkerPay(String workerId, Double settledAmount, String settledCurrency) {
    }

    // no worker = an ordinary cost. In the worker's currency the payment settles its amount;
    // in another currency the user gives how much of the wage it settles (the exchange rate).
    public WorkerPay workerPayFor(String projectId, String workerId, Double settledAmount,
                                  double amount, String currency, User user) {
        if (workerId == null || workerId.isBlank()) return new WorkerPay(null, null, null);
        if (projectId == null) throw new IllegalArgumentException("A worker needs a project");
        String id = workerId.trim();
        Project project = owned(projectId, user);
        ProjectWorker worker = project.getWorkers() == null ? null
                : project.getWorkers().stream().filter(w -> id.equals(w.getId())).findFirst().orElse(null);
        if (worker == null) throw new IllegalArgumentException("Unknown worker");
        if (worker.getCurrency().equalsIgnoreCase(currency)) return new WorkerPay(id, amount, worker.getCurrency());
        if (settledAmount == null || settledAmount.isNaN() || settledAmount.isInfinite() || settledAmount <= 0) {
            throw new IllegalArgumentException("How much of the wage does this payment settle in " + worker.getCurrency() + "?");
        }
        return new WorkerPay(id, Math.round(settledAmount * 100.0) / 100.0, worker.getCurrency());
    }

    // ---------- stock ----------

    // stock bought by an expense; no item = an ordinary cost
    public record Purchase(String itemId, Double quantity, Double costAmount) {
    }

    // The item, units and cost (in the item's currency) to store on an expense. In the item's
    // currency the cost is the amount; in another currency the user gives it (the exchange rate).
    public Purchase purchaseFor(String projectId, String itemId, Double quantity, Double costAmount,
                                double amount, String currency, User user) {
        if (itemId == null || itemId.isBlank()) return new Purchase(null, null, null);
        if (projectId == null) throw new IllegalArgumentException("An item needs a project");
        String id = itemId.trim();
        Project project = owned(projectId, user);
        ProjectItem item = project.getItems() == null ? null
                : project.getItems().stream().filter(i -> id.equals(i.getId())).findFirst().orElse(null);
        if (item == null) throw new IllegalArgumentException("Unknown item");
        if (quantity == null || quantity.isNaN() || quantity.isInfinite() || quantity <= 0) {
            throw new IllegalArgumentException("How many units were bought?");
        }
        if (item.getCurrency() == null || item.getCurrency().equalsIgnoreCase(currency)) {
            return new Purchase(id, quantity, amount);
        }
        if (costAmount == null || costAmount.isNaN() || costAmount.isInfinite() || costAmount <= 0) {
            throw new IllegalArgumentException("What did the units cost in " + item.getCurrency() + "?");
        }
        return new Purchase(id, quantity, Math.round(costAmount * 100.0) / 100.0);
    }

    // ---------- helpers ----------

    private boolean ownsAccount(String accountId, User user) {
        return accountRepository.findById(accountId)
                .map(a -> a.getUser() != null && user.getId().equals(a.getUser().getId()))
                .orElse(false);
    }

    private ProjectResponse setStatus(String id, ProjectStatus status) {
        User user = userUtils.getCurrentAuthenticatedUser();
        Project project = owned(id, user);
        project.setStatus(status);
        project.setClosedAt(status == ProjectStatus.CLOSED ? LocalDateTime.now() : null);
        return toResponse(projectRepository.save(project), linkedTo(id, user));
    }

    private void fill(Project project, ProjectRequest request) {
        ProjectRules.dates(request.getStartDate(), request.getEndDate());
        Double budget = ProjectRules.budget(request.getBudget(), request.getBudgetCurrency());
        project.setName(ProjectRules.name(request.getName()));
        project.setKind(ProjectRules.kind(request.getKind()));
        project.setNotes(ProjectRules.notes(request.getNotes()));
        project.setStartDate(request.getStartDate());
        project.setEndDate(request.getEndDate());
        project.setBudget(budget);
        project.setBudgetCurrency(budget == null ? null : currencyCatalog.requireEnabled(request.getBudgetCurrency()));
    }

    private Project owned(String id, User user) {
        return projectRepository.findByIdAndUser(id, user)
                .orElseThrow(() -> new ResourceNotFoundException("Project not found"));
    }

    // the rows linked to one project and their money
    private static final class Linked {
        private final List<ProjectTotals.Flow> flows = new ArrayList<>();
        private final List<PartnerBalances.PartnerFlow> partnerFlows = new ArrayList<>();
        private final Set<String> partnerIds = new HashSet<>();
        private final List<ClientBalances.Sold> sold = new ArrayList<>();
        private final List<ClientBalances.Paid> paid = new ArrayList<>();
        private final Set<String> clientIds = new HashSet<>();
        private final Set<String> itemIds = new HashSet<>();
        private final List<ItemStocks.Bought> bought = new ArrayList<>();
        private final List<ItemStocks.SoldUnits> soldUnits = new ArrayList<>();
        private final Set<String> workerIds = new HashSet<>();
        private final List<WorkerWages.Day> days = new ArrayList<>();
        private final List<WorkerWages.Payment> workerPayments = new ArrayList<>();
        private long rows;


        void add(ProjectTotals.Flow flow) {
            flows.add(flow);
            rows++;
        }

        void add(List<ProjectTotals.Flow> transferFlows) {
            flows.addAll(transferFlows);
            rows++;
        }

        // a partner's money (cancelled rows count for nothing, like in the totals)
        void partner(String partnerId, String currency, double amount, boolean capital, Boolean cancelled) {
            if (partnerId == null) return;
            partnerIds.add(partnerId);
            if (Boolean.TRUE.equals(cancelled)) return;
            partnerFlows.add(new PartnerBalances.PartnerFlow(partnerId, currency, amount, capital));
        }

        void add(Incomse income) {
            add(flowOf(income));
            // income the partner took himself: received by him
            partner(income.getPartnerId(), income.getCurrency(), income.getAmount(), false, income.getCancelled());
            // a payment from a client: it settles part of his debt
            if (income.getClientId() != null) {
                clientIds.add(income.getClientId());
                double settled = income.getSettledAmount() == null ? income.getAmount() : income.getSettledAmount();
                String currency = income.getSettledCurrency() == null ? income.getCurrency() : income.getSettledCurrency();
                paid.add(new ClientBalances.Paid(income.getClientId(), currency, settled,
                        Boolean.TRUE.equals(income.getCancelled())));
            }
        }

        // a sale line: no money moves, the client owes it
        void add(ProjectSale sale) {
            sold.add(new ClientBalances.Sold(sale.getClientId(), sale.getCurrency(), sale.getAmount()));
            if (sale.getClientId() != null) clientIds.add(sale.getClientId());
            if (sale.getItemId() != null) {
                itemIds.add(sale.getItemId());
                soldUnits.add(new ItemStocks.SoldUnits(sale.getItemId(), sale.getQuantity(), sale.getCurrency(), sale.getAmount()));
            }
        }

        void add(Expense expense) {
            add(flowOf(expense));
            // a payment to a worker: it settles part of his wage
            if (expense.getWorkerId() != null) {
                workerIds.add(expense.getWorkerId());
                workerPayments.add(new WorkerWages.Payment(expense.getWorkerId(),
                        expense.getSettledCurrency() == null ? expense.getCurrency() : expense.getSettledCurrency(),
                        expense.getSettledAmount() == null ? expense.getAmount() : expense.getSettledAmount(),
                        Boolean.TRUE.equals(expense.getCancelled())));
            }
            // a cost the partner paid himself: his capital
            partner(expense.getPartnerId(), expense.getCurrency(), expense.getAmount(), true, expense.getCancelled());
            // stock bought for an item
            if (expense.getItemId() != null) {
                itemIds.add(expense.getItemId());
                bought.add(new ItemStocks.Bought(expense.getItemId(),
                        expense.getQuantity() == null ? 0 : expense.getQuantity(),
                        expense.getCostAmount() == null ? expense.getAmount() : expense.getCostAmount(),
                        expense.getCurrency(), expense.getAmount(), Boolean.TRUE.equals(expense.getCancelled())));
            }
        }

        // one partner paid another: the payer gave back part of what he got, the receiver got it
        // (no money of the project moves, so the totals and the profit stay the same)
        void add(ProjectSettlement settlement) {
            partner(settlement.getFromPartnerId(), settlement.getCurrency(), -settlement.getAmount(), false, false);
            partner(settlement.getToPartnerId(), settlement.getCurrency(), settlement.getAmount(), false, false);
        }

        void add(Transfer transfer) {
            add(flowsOf(transfer));
            if (transfer.getPartnerRole() == PartnerRole.CAPITAL) {
                // from the partner's account: what he sent
                partner(transfer.getPartnerId(), transfer.getSourceCurrency(),
                        transfer.getAmountSent() == null ? 0 : transfer.getAmountSent(), true, transfer.getCancelled());
            } else if (transfer.getPartnerRole() == PartnerRole.DISTRIBUTION) {
                // to the partner's account: what he received
                partner(transfer.getPartnerId(), transfer.getDestinationCurrency(),
                        transfer.getAmountReceived(), false, transfer.getCancelled());
            }
        }
    }

    private Linked linkedTo(String projectId, User user) {
        Linked linked = new Linked();
        incomseRepository.findAllByUserAndProjectId(user, projectId).forEach(linked::add);
        expenseRepository.findAllByUserAndProjectId(user, projectId).forEach(linked::add);
        transferRepository.findAllByUserAndProjectId(user, projectId).forEach(linked::add);
        saleRepository.findByUserAndProjectIdOrderByDateDesc(user, projectId).forEach(linked::add);
        settlementRepository.findByUserAndProjectIdOrderByDateDesc(user, projectId).forEach(linked::add);
        attendanceRepository.findByUserAndProjectId(user, projectId).forEach(a -> {
            linked.workerIds.add(a.getWorkerId());
            linked.days.add(new WorkerWages.Day(a.getWorkerId(), a.getDate(), a.isPaid()));
        });
        return linked;
    }

    private static ProjectTotals.Flow flowOf(Incomse income) {
        return new ProjectTotals.Flow(income.getCurrency(), income.getAmount(), Boolean.TRUE.equals(income.getCancelled()));
    }

    private static ProjectTotals.Flow flowOf(Expense expense) {
        return new ProjectTotals.Flow(expense.getCurrency(), -expense.getAmount(), Boolean.TRUE.equals(expense.getCancelled()));
    }

    // a transfer only moves the user's own money; for a project only its fees count
    // (a fee paid is a cost, a fee received is money in); no fee = nothing to add
    private static List<ProjectTotals.Flow> flowsOf(Transfer transfer) {
        boolean cancelled = Boolean.TRUE.equals(transfer.getCancelled());
        return List.of(
                new ProjectTotals.Flow(TransferEffects.sendFeeCurrency(transfer),
                        TransferEffects.signedFee(transfer.getSendFee(), transfer.getSendFeeDirection()), cancelled),
                new ProjectTotals.Flow(TransferEffects.receiveFeeCurrency(transfer),
                        TransferEffects.signedFee(transfer.getReceiveFee(), transfer.getReceiveFeeDirection()), cancelled));
    }

    private static ProjectResponse toResponse(Project p, Linked linked) {
        List<ProjectTotal> totals = ProjectTotals.of(linked.flows);
        List<ItemStock> stock = ItemStocks.of(p.getItems(), linked.bought, linked.soldUnits);
        return new ProjectResponse(p.getId(), p.getName(), p.getKind() == null ? null : p.getKind().name(),
                p.getStatus() == null ? ProjectStatus.ACTIVE.name() : p.getStatus().name(),
                p.getStartDate(), p.getEndDate(), p.getNotes(), p.getBudget(), p.getBudgetCurrency(),
                p.getCreatedAt(), p.getClosedAt(), totals, linked.rows,
                PartnerBalances.of(p.getPartners(), totals, linked.partnerFlows),
                ClientBalances.of(p.getClients(), linked.sold, linked.paid),
                p.getItems() == null ? List.of() : p.getItems(),
                SalesTotals.of(linked.sold, linked.paid, totals, stock, linked.bought),
                linked.sold.size(),
                stock,
                p.getWorkers() == null ? List.of() : p.getWorkers(),
                WorkerWages.of(p.getWorkers(), linked.days, linked.workerPayments, WorkerRules.today()));
    }
}