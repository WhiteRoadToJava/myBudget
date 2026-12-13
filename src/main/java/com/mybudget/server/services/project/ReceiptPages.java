package com.mybudget.server.services.project;

import com.mybudget.server.util.images.ImageFiles;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Base64;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

// The "Receipts" pages of a PDF: each photo with its date, kind, amount, description and partner.
// The photo is put in the page itself (data: URI), read from the upload folder.
// The PDF renderer shows JPEG, PNG and GIF; a WebP or HEIC photo gets a line saying it can not be shown.
@Slf4j
@Component
public class ReceiptPages {

    // a report with hundreds of photos gets too big to send: the rest is counted, not shown
    public static final int MAX_RECEIPTS = 100;
    private static final DateTimeFormatter DAY = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    @Value("${upload.dir}")
    private String uploadDir;

    // what the template needs: { list: [ {date, kind, amount, description, partner, src} ], more: n }
    public Map<String, Object> forTemplate(List<ProjectReceipts.Receipt> receipts, Map<String, String> words,
                                           Map<String, String> partnerNames) {
        List<Map<String, Object>> list = new ArrayList<>();
        for (ProjectReceipts.Receipt r : receipts.subList(0, Math.min(receipts.size(), MAX_RECEIPTS))) {
            Map<String, Object> row = new HashMap<>();
            row.put("date", r.date() == null ? "" : r.date().format(DAY));
            row.put("kind", words.getOrDefault(r.kind(), r.kind()));
            row.put("amount", money(r.amount()) + " " + (r.currency() == null ? "" : r.currency()));
            row.put("description", r.description() == null ? "" : r.description());
            row.put("partner", r.partnerId() == null ? "" : partnerNames.getOrDefault(r.partnerId(), ""));
            row.put("src", dataUri(r.filename()));
            list.add(row);
        }
        Map<String, Object> result = new HashMap<>();
        result.put("list", list);
        result.put("more", Math.max(0, receipts.size() - MAX_RECEIPTS));
        return result;
    }

    // the photo inside the page, or null when it is missing or of a kind the PDF can not show
    private String dataUri(String filename) {
        String type = ImageFiles.contentType(filename);
        if (!type.equals("image/jpeg") && !type.equals("image/png") && !type.equals("image/gif")) return null;
        Path file = ImageFiles.inside(Paths.get(uploadDir), filename);
        if (file == null || !Files.isRegularFile(file)) return null;
        try {
            return "data:" + type + ";base64," + Base64.getEncoder().encodeToString(Files.readAllBytes(file));
        } catch (IOException e) {
            log.warn("Could not read the receipt {}: {}", filename, e.toString());
            return null;
        }
    }

    // 22,616.82 with Latin digits in every language
    private static String money(double value) {
        return new DecimalFormat("#,##0.00", DecimalFormatSymbols.getInstance(Locale.US)).format(value);
    }
}