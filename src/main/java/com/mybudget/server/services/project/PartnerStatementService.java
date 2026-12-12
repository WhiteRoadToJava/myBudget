package com.mybudget.server.services.project;

import com.mybudget.server.dto.project.PartnerAmount;
import com.mybudget.server.dto.project.PartnerBalance;
import com.mybudget.server.dto.project.ProjectResponse;
import com.mybudget.server.exeptions.ResourceNotFoundException;
import com.mybudget.server.modules.Expense;
import com.mybudget.server.modules.Incomse;
import com.mybudget.server.modules.Transfer;
import com.mybudget.server.modules.User;
import com.mybudget.server.repositories.ExpenseRepository;
import com.mybudget.server.repositories.IncomseRepository;
import com.mybudget.server.repositories.ProjectSettlementRepository;
import com.mybudget.server.repositories.TransferRepository;
import com.mybudget.server.services.statement.StatementService;
import com.mybudget.server.util.UserUtils;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.thymeleaf.TemplateEngine;
import org.thymeleaf.context.Context;

import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * One partner's statement in one project, as a PDF: his numbers per currency (capital, part of
 * the profit, received, still due) and every line, oldest first. Rendered from
 * templates/partner-statement.html with the same fonts as the account statement.
 */
@Service
@RequiredArgsConstructor
public class PartnerStatementService {

    private static final DateTimeFormatter DAY = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private static final DateTimeFormatter MOMENT = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");
    private static final ZoneId ZONE = ZoneId.of("Asia/Damascus");

    private final ProjectService projectService;
    private final IncomseRepository incomseRepository;
    private final ExpenseRepository expenseRepository;
    private final TransferRepository transferRepository;
    private final ProjectSettlementRepository settlementRepository;
    private final StatementService statementService;
    private final TemplateEngine templateEngine;
    private final ReceiptPages receiptPages;
    private final UserUtils userUtils;

    public byte[] pdf(String projectId, String partnerId, String lang, boolean receipts) {
        ProjectResponse project = projectService.get(projectId);   // checks the owner
        PartnerBalance partner = project.partners().stream()
                .filter(p -> p.id().equals(partnerId))
                .findFirst()
                .orElseThrow(() -> new ResourceNotFoundException("Partner not found"));
        User user = userUtils.getCurrentAuthenticatedUser();
        List<Incomse> incomes = incomseRepository.findAllByUserAndProjectId(user, projectId);
        List<Expense> expenses = expenseRepository.findAllByUserAndProjectId(user, projectId);
        List<Transfer> transfers = transferRepository.findAllByUserAndProjectId(user, projectId);
        List<PartnerStatementRows.Row> rows = PartnerStatementRows.of(partnerId, incomes, expenses, transfers,
                settlementRepository.findByUserAndProjectIdOrderByDateDesc(user, projectId),
                project.partners().stream().collect(java.util.stream.Collectors.toMap(PartnerBalance::id, PartnerBalance::name, (a, b) -> a)));
                incomseRepository.findAllByUserAndProjectId(user, projectId),
                expenseRepository.findAllByUserAndProjectId(user, projectId),
                transferRepository.findAllByUserAndProjectId(user, projectId),
                settlementRepository.findByUserAndProjectIdOrderByDateDesc(user, projectId),
                project.partners().stream().collect(java.util.stream.Collectors.toMap(PartnerBalance::id, PartnerBalance::name, (a, b) -> a)));
        Map<String, String> words = PartnerStatementTexts.of(lang);

        // one section per currency: his numbers, then his lines in that currency
        Set<String> currencies = new LinkedHashSet<>();
        partner.amounts().forEach(a -> currencies.add(a.currency()));
        rows.forEach(r -> currencies.add(r.currency()));
        List<Map<String, Object>> sections = new ArrayList<>();
        for (String currency : currencies) {
            PartnerAmount a = partner.amounts().stream().filter(x -> x.currency().equals(currency))
                    .findFirst().orElse(new PartnerAmount(currency, 0, 0, 0, 0));
            sections.add(Map.of(
                    "currency", currency,
                    "capital", money(a.capital()),
                    "profitShare", money(a.profitShare()),
                    "received", money(a.received()),
                    "due", money(Math.abs(a.due())),
                    "overpaid", a.due() < 0,
                    "rows", rows.stream().filter(r -> currency.equals(r.currency())).map(r -> Map.of(
                            "date", r.date() == null ? "" : r.date().format(DAY),
                            "operation", words.getOrDefault(r.kind(), r.kind()),
                            "description", r.description() == null ? "" : r.description(),
                            "amount", money(r.amount()),
                            "capital", r.capital()
                    )).toList()));
        }

        Context context = new Context();
        context.setVariable("t", words);
        context.setVariable("dir", PartnerStatementTexts.isRtl(lang) ? "rtl" : "ltr");
        context.setVariable("lang", PartnerStatementTexts.language(lang));
        context.setVariable("project", project.name());
        context.setVariable("partner", partner.name());
        context.setVariable("share", money(partner.share()).replaceAll("\\.00$", "") + "%");
        context.setVariable("printed", LocalDateTime.now(ZONE).format(MOMENT));
        context.setVariable("sections", sections);
        if (receipts) {
            context.setVariable("rt", ReceiptTexts.of(lang));
            context.setVariable("receipts", receiptPages.forTemplate(
                    ProjectReceipts.of(incomes, expenses, transfers, partnerId), ReceiptTexts.of(lang),
                    Map.of(partner.id(), partner.name())));
        }
        String html = templateEngine.process("partner-statement", context);
        return statementService.render(html, PartnerStatementTexts.isRtl(lang));
    }

    // a file name the browser can save, without Arabic or spaces
    public static String fileName(String partnerName) {
        String safe = partnerName == null ? "" : partnerName.replaceAll("[^A-Za-z0-9_-]+", "-").replaceAll("^-+|-+$", "");
        return (safe.isEmpty() ? "partner" : safe) + "-statement.pdf";
    }

    // 22,616.82 with Latin digits in every language
    private static String money(double value) {
        return new DecimalFormat("#,##0.00", DecimalFormatSymbols.getInstance(Locale.US)).format(value);
    }
}