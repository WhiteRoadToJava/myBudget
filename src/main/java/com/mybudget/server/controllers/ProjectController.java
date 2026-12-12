package com.mybudget.server.controllers;

import com.mybudget.server.dto.project.ClientRequest;
import com.mybudget.server.dto.project.ItemRequest;
import com.mybudget.server.dto.project.PartnerRequest;
import com.mybudget.server.dto.project.ProjectRequest;
import com.mybudget.server.dto.project.ProjectResponse;
import com.mybudget.server.dto.project.SaleRequest;
import com.mybudget.server.dto.project.SaleResponse;
import com.mybudget.server.services.project.PartnerStatementService;
import com.mybudget.server.services.project.ProjectSaleService;
import com.mybudget.server.services.project.ProjectSettlementService;
import com.mybudget.server.dto.project.SettlementRequest;
import com.mybudget.server.dto.project.SettlementResponse;
import com.mybudget.server.services.project.ProjectReportService;
import com.mybudget.server.services.project.ProjectService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.*;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/user/projects")
@RequiredArgsConstructor
public class ProjectController {
    private final ProjectService projectService;
    private final PartnerStatementService partnerStatementService;
    private final ProjectSaleService projectSaleService;
    private final ProjectSettlementService projectSettlementService;
    private final ProjectReportService projectReportService;

    @GetMapping
    public ResponseEntity<List<ProjectResponse>> list() {
        return ResponseEntity.ok(projectService.list());
    }

    @GetMapping("/{id}")
    public ResponseEntity<ProjectResponse> get(@PathVariable String id) {
        return ResponseEntity.ok(projectService.get(id));
    }

    @PostMapping
    public ResponseEntity<ProjectResponse> create(@RequestBody ProjectRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(projectService.create(request));
    }

    @PutMapping("/{id}")
    public ResponseEntity<ProjectResponse> update(@PathVariable String id, @RequestBody ProjectRequest request) {
        return ResponseEntity.ok(projectService.update(id, request));
    }

    @PatchMapping("/{id}/close")
    public ResponseEntity<ProjectResponse> close(@PathVariable String id) {
        return ResponseEntity.ok(projectService.close(id));
    }

    @PatchMapping("/{id}/reopen")
    public ResponseEntity<ProjectResponse> reopen(@PathVariable String id) {
        return ResponseEntity.ok(projectService.reopen(id));
    }

    // the whole partners list; the shares add up to 100
    @PutMapping("/{id}/partners")
    public ResponseEntity<ProjectResponse> updatePartners(@PathVariable String id,
                                                          @RequestBody List<PartnerRequest> partners) {
        return ResponseEntity.ok(projectService.updatePartners(id, partners));
    }

    // the whole clients list; a client with sales or payments cannot be removed (409)
    @PutMapping("/{id}/clients")
    public ResponseEntity<ProjectResponse> updateClients(@PathVariable String id,
                                                         @RequestBody List<ClientRequest> clients) {
        return ResponseEntity.ok(projectService.updateClients(id, clients));
    }

    // the app opened WhatsApp with a reminder for this client: remember when
    @PostMapping("/{id}/clients/{clientId}/reminded")
    public ResponseEntity<ProjectResponse> reminded(@PathVariable String id, @PathVariable String clientId) {
        return ResponseEntity.ok(projectService.markReminded(id, clientId));
    }

    // the whole items list; an item with sales or purchases cannot be removed (409)
    @PutMapping("/{id}/items")
    public ResponseEntity<ProjectResponse> updateItems(@PathVariable String id,
                                                       @RequestBody List<ItemRequest> items) {
        return ResponseEntity.ok(projectService.updateItems(id, items));
    }

    @GetMapping("/{id}/sales")
    public ResponseEntity<List<SaleResponse>> sales(@PathVariable String id) {
        return ResponseEntity.ok(projectSaleService.list(id));
    }

    @PostMapping("/{id}/sales")
    public ResponseEntity<SaleResponse> createSale(@PathVariable String id, @RequestBody SaleRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(projectSaleService.create(id, request));
    }

    @PutMapping("/{id}/sales/{saleId}")
    public ResponseEntity<SaleResponse> updateSale(@PathVariable String id, @PathVariable String saleId,
                                                   @RequestBody SaleRequest request) {
        return ResponseEntity.ok(projectSaleService.update(id, saleId, request));
    }

    // settlements between the partners (one paid another), newest first
    @GetMapping("/{id}/settlements")
    public ResponseEntity<List<SettlementResponse>> settlements(@PathVariable String id) {
        return ResponseEntity.ok(projectSettlementService.list(id));
    }

    @PostMapping("/{id}/settlements")
    public ResponseEntity<SettlementResponse> createSettlement(@PathVariable String id, @RequestBody SettlementRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(projectSettlementService.create(id, request));
    }

    @DeleteMapping("/{id}/settlements/{settlementId}")
    public ResponseEntity<Void> deleteSettlement(@PathVariable String id, @PathVariable String settlementId) {
        projectSettlementService.delete(id, settlementId);
        return ResponseEntity.noContent().build();
    }

    @DeleteMapping("/{id}/sales/{saleId}")
    public ResponseEntity<Void> deleteSale(@PathVariable String id, @PathVariable String saleId) {
        projectSaleService.delete(id, saleId);
        return ResponseEntity.noContent().build();
    }

    // only a project without transactions; otherwise 409 and the page offers to close it
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable String id) {
        projectService.delete(id);
        return ResponseEntity.noContent().build();
    }

    // one partner's statement in this project as a PDF, in the user's language
    @GetMapping("/{id}/partners/{partnerId}/statement.pdf")
    public ResponseEntity<byte[]> partnerStatement(@PathVariable String id, @PathVariable String partnerId,
                                                   @RequestParam(defaultValue = "ar") String lang) {
        byte[] pdf = partnerStatementService.pdf(id, partnerId, lang);
        return ResponseEntity.ok()
                .contentType(MediaType.APPLICATION_PDF)
                .header(HttpHeaders.CONTENT_DISPOSITION, ContentDisposition.attachment()
                        .filename(PartnerStatementService.fileName(partnerId)).build().toString())
                .body(pdf);
    }

    // one client's statement in this project as a PDF, in the user's language
    @GetMapping("/{id}/clients/{clientId}/statement.pdf")
    public ResponseEntity<byte[]> clientStatement(@PathVariable String id, @PathVariable String clientId,
                                                  @RequestParam(defaultValue = "ar") String lang) {
        return pdf(projectReportService.clientPdf(id, clientId, lang), ProjectReportService.fileName(clientId, "client"));
    }

    // the project report: money, sales, stock, clients and partners
    @GetMapping("/{id}/report.pdf")
    public ResponseEntity<byte[]> report(@PathVariable String id, @RequestParam(defaultValue = "ar") String lang) {
        return pdf(projectReportService.reportPdf(id, lang), ProjectReportService.fileName(id, "project"));
    }

    private static ResponseEntity<byte[]> pdf(byte[] body, String fileName) {
        return ResponseEntity.ok()
                .contentType(MediaType.APPLICATION_PDF)
                .header(HttpHeaders.CONTENT_DISPOSITION, ContentDisposition.attachment().filename(fileName).build().toString())
                .body(body);
    }

    // one partner's statement in this project as a PDF, in the user's language
    @GetMapping("/{id}/partners/{partnerId}/statement.pdf")
    public ResponseEntity<byte[]> partnerStatement(@PathVariable String id, @PathVariable String partnerId,
                                                   @RequestParam(defaultValue = "ar") String lang,
                                                   @RequestParam(defaultValue = "false") boolean receipts) {
        byte[] pdf = partnerStatementService.pdf(id, partnerId, lang, receipts);
        // ... the rest unchanged

        // the project report: money, sales, stock, clients and partners
        @GetMapping("/{id}/report.pdf")
        public ResponseEntity<byte[]> report(@PathVariable String id, @RequestParam(defaultValue = "ar") String lang,
        @RequestParam(defaultValue = "false") boolean receipts) {
            return pdf(projectReportService.reportPdf(id, lang, receipts), ProjectReportService.fileName(id, "project"));
        }
}
