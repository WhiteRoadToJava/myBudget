package com.mybudget.server.services.project;

import com.mybudget.server.dto.project.ClientAmount;
import com.mybudget.server.dto.project.ClientBalance;
import com.mybudget.server.dto.project.ItemStock;
import com.mybudget.server.dto.project.PartnerAmount;
import com.mybudget.server.dto.project.ProjectResponse;
import com.mybudget.server.exeptions.ResourceNotFoundException;
import com.mybudget.server.modules.User;
import com.mybudget.server.repositories.ExpenseRepository;
import com.mybudget.server.repositories.IncomseRepository;
import com.mybudget.server.repositories.ProjectSaleRepository;
import com.mybudget.server.repositories.TransferRepository;
import com.mybudget.server.services.statement.StatementService;
import com.mybudget.server.util.UserUtils;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.thymeleaf.TemplateEngine;
import org.thymeleaf.context.Context;

import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * PDFs of a project, with the fonts of the account statement:
 * a client's statement (templates/client-statement.html) and the project report
 * (templates/project-report.html: money, sales, stock, clients and partners).
 */
@Service
@RequiredArgsConstructor
public class ProjectReportService {

    private static final DateTimeFormatter DAY = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private static final DateTimeFormatter MOMENT = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");
    private static final ZoneId ZONE = ZoneId.of("Asia/Damascus");

    private final ProjectService projectService;
    private final ProjectSaleRepository saleRepository;
    private final IncomseRepository incomseRepository;
    private final StatementService statementService;
    private final TemplateEngine templateEngine;
    private final UserUtils userUtils;
    private final ExpenseRepository expenseRepository;
    private final TransferRepository transferRepository;
    private final ReceiptPages receiptPages;

    // ---------- a client's statement ----------

    public byte[] clientPdf(String projectId, String clientId, String lang) {
        ProjectResponse project = projectService.get(projectId);   // checks the owner
        ClientBalance client = project.clients().stream().filter(c -> c.id().equals(clientId)).findFirst()
                .orElseThrow(() -> new ResourceNotFoundException("Client not found"));
        User user = userUtils.getCurrentAuthenticatedUser();
        List<ClientStatementRows.Row> rows = ClientStatementRows.of(clientId,
                saleRepository.findByUserAndProjectIdOrderByDateDesc(user, projectId),
                incomseRepository.findAllByUserAndProjectId(user, projectId), project.items());
        Map<String, String> words = ProjectReportTexts.of(lang);

        Set<String> currencies = new LinkedHashSet<>();
        client.amounts().forEach(a -> currencies.add(a.currency()));
        rows.forEach(r -> currencies.add(r.currency()));
        List<Map<String, Object>> sections = new ArrayList<>();
        for (String currency : currencies) {
            ClientAmount a = client.amounts().stream().filter(x -> x.currency().equals(currency)).findFirst()
                    .orElse(new ClientAmount(currency, 0, 0, 0));
            sections.add(Map.of(
                    "currency", currency,
                    "sold", money(a.sold()),
                    "paid", money(a.paid()),
                    "due", money(Math.abs(a.due())),
                    "ahead", a.due() < 0,
                    "rows", rows.stream().filter(r -> currency.equals(r.currency())).map(r -> Map.of(
                            "date", r.date() == null ? "" : r.date().format(DAY),
                            "operation", words.getOrDefault(r.kind(), r.kind()),
                            "description", r.description() == null ? "" : r.description(),
                            "amount", money(r.amount()),
                            "sale", r.sale(),
                            "balance", money(r.balance())
                    )).toList()));
        }

        Context context = base(words, lang);
        context.setVariable("project", project.name());
        context.setVariable("client", client.name());
        context.setVariable("phone", client.phone() == null ? "" : client.phone());
        context.setVariable("sections", sections);
        return render("client-statement", context, lang);
    }

    // ---------- the project report ----------

    public byte[] reportPdf(String projectId, String lang, boolean receipts) {
        ProjectResponse p = projectService.get(projectId);   // checks the owner
        Map<String, String> words = ProjectReportTexts.of(lang);
        boolean withStock = p.stock().stream().anyMatch(s -> s.trackStock() || s.bought() > 0);

        Context context = base(words, lang);
        context.setVariable("project", p.name());
        context.setVariable("status", words.get("CLOSED".equals(p.status()) ? "closed" : "active"));
        context.setVariable("dates", p.startDate() == null && p.endDate() == null ? ""
                : day(p.startDate()) + " – " + day(p.endDate()));
        context.setVariable("notes", p.notes() == null ? "" : p.notes());
        context.setVariable("budget", p.budget() == null ? "" : money(p.budget()) + " " + p.budgetCurrency());
        context.setVariable("totals", p.totals().stream().map(t -> Map.of(
                "currency", t.currency(), "moneyIn", money(t.moneyIn()), "moneyOut", money(t.moneyOut()),
                "profit", money(t.profit()), "loss", t.profit() < 0)).toList());
        context.setVariable("withStock", withStock);
        context.setVariable("sales", p.sales().stream().map(s -> Map.of(
                "currency", s.currency(), "sales", money(s.sales()), "owed", money(s.owed()),
                "profit", money(withStock ? s.profit() : s.salesProfit()),
                "loss", (withStock ? s.profit() : s.salesProfit()) < 0,
                "costOfSold", money(s.costOfSold()), "runningCosts", money(s.runningCosts()))).toList());
        Map<String, String> units = new HashMap<>();
        p.items().forEach(i -> units.put(i.getId(), "OTHER".equals(i.getUnit()) ? i.getUnitLabel()
                : ProjectReportTexts.unit(lang, i.getUnit())));
        context.setVariable("stock", p.stock().stream().filter(s -> s.trackStock() || s.bought() > 0)
                .map(s -> stockRow(s, units.getOrDefault(s.id(), ""))).toList());
        List<Map<String, Object>> clients = new ArrayList<>();
        for (ClientBalance c : p.clients()) {
            for (ClientAmount a : c.amounts()) {
                clients.add(Map.of("name", c.name(), "currency", a.currency(), "sold", money(a.sold()),
                        "paid", money(a.paid()), "due", money(a.due()), "owes", a.due() > 0));
            }
        }
        context.setVariable("clients", clients);
        List<Map<String, Object>> partners = new ArrayList<>();
        p.partners().forEach(partner -> {
            for (PartnerAmount a : partner.amounts()) {
                partners.add(Map.of("name", partner.name(),
                        "share", money(partner.share()).replaceAll("\\.00$", "") + "%",
                        "currency", a.currency(), "capital", money(a.capital()), "profitShare", money(a.profitShare()),
                        "received", money(a.received()), "due", money(a.due())));
            }
        });
        context.setVariable("partners", partners);
        if (receipts) {
            User user = userUtils.getCurrentAuthenticatedUser();
            Map<String, String> names = new HashMap<>();
            p.partners().forEach(partner -> names.put(partner.id(), partner.name()));
            context.setVariable("rt", ReceiptTexts.of(lang));
            context.setVariable("receipts", receiptPages.forTemplate(ProjectReceipts.of(
                            incomseRepository.findAllByUserAndProjectId(user, projectId),
                            expenseRepository.findAllByUserAndProjectId(user, projectId),
                            transferRepository.findAllByUserAndProjectId(user, projectId), null),
                    ReceiptTexts.of(lang), names));
        }
        return render("project-report", context, lang);
    }

    // a file name the browser can save, without Arabic or spaces
    public static String fileName(String name, String fallback) {
        String safe = name == null ? "" : name.replaceAll("[^A-Za-z0-9_-]+", "-").replaceAll("^-+|-+$", "");
        return (safe.isEmpty() ? fallback : safe) + ".pdf";
    }

    // ---------- helpers ----------

    private static Map<String, Object> stockRow(ItemStock s, String unit) {
        String u = unit == null || unit.isBlank() ? "" : " " + unit;
        return Map.of("name", s.name(), "currency", s.currency() == null ? "" : s.currency(),
                "bought", units(s.bought()) + u, "sold", units(s.sold()) + u, "left", units(s.left()) + u,
                "averageCost", money(s.averageCost()), "profit", money(s.profit()), "loss", s.profit() < 0,
                "stockValue", money(s.stockValue()));
    }

    private Context base(Map<String, String> words, String lang) {
        Context context = new Context();
        context.setVariable("t", words);
        context.setVariable("dir", PartnerStatementTexts.isRtl(lang) ? "rtl" : "ltr");
        context.setVariable("lang", PartnerStatementTexts.language(lang));
        context.setVariable("printed", LocalDateTime.now(ZONE).format(MOMENT));
        return context;
    }

    private byte[] render(String template, Context context, String lang) {
        String html = templateEngine.process(template, context);
        return statementService.render(html, PartnerStatementTexts.isRtl(lang));
    }

    private static String day(LocalDate date) {
        return date == null ? "…" : date.format(DAY);
    }

    private static String units(double value) {
        return value == Math.rint(value) ? String.valueOf((long) value) : money(value);
    }

    // 22,616.82 with Latin digits in every language
    private static String money(double value) {
        return new DecimalFormat("#,##0.00", DecimalFormatSymbols.getInstance(Locale.US)).format(value);
    }
}
