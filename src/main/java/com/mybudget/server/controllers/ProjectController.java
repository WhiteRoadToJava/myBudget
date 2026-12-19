package com.mybudget.server.controllers;

import com.mybudget.server.dto.project.*;
import com.mybudget.server.services.project.*;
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
    private final ProjectAttendanceService projectAttendanceService;
    private final WorkerAccountService workerAccountService;
    private final ProjectMessageService projectMessageService;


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

    // the whole workers list; a worker with days or payments cannot be removed (409)
    @PutMapping("/{id}/workers")
    public ResponseEntity<ProjectResponse> updateWorkers(@PathVariable String id,
                                                         @RequestBody List<WorkerRequest> workers) {
        return ResponseEntity.ok(projectService.updateWorkers(id, workers));
    }

    // a link for the worker to use MyBudget (sent by WhatsApp); an older link stops working
    @PostMapping("/{id}/workers/{workerId}/invite")
    public ResponseEntity<WorkerInviteResponse> inviteWorker(@PathVariable String id, @PathVariable String workerId) {
        return ResponseEntity.ok(workerAccountService.invite(id, workerId));
    }

    // the worker no longer sees his work in the app; his days and payments stay
    @DeleteMapping("/{id}/workers/{workerId}/link")
    public ResponseEntity<Void> unlinkWorker(@PathVariable String id, @PathVariable String workerId) {
        workerAccountService.unlink(id, workerId);
        return ResponseEntity.noContent().build();
    }

    // the thread with one worker (his messages become read)
    @GetMapping("/{id}/workers/{workerId}/messages")
    public ResponseEntity<List<MessageResponse>> workerMessages(@PathVariable String id, @PathVariable String workerId) {
        return ResponseEntity.ok(projectMessageService.ownerThread(id, workerId));
    }

    @PostMapping("/{id}/workers/{workerId}/messages")
    public ResponseEntity<MessageResponse> replyToWorker(@PathVariable String id, @PathVariable String workerId,
                                                         @RequestBody MessageRequest message) {
        return ResponseEntity.ok(projectMessageService.ownerSend(id, workerId, message));
    }

    // an objection is resolved, with an optional answer; returns the thread
    @PutMapping("/{id}/workers/{workerId}/messages/{messageId}/resolve")
    public ResponseEntity<List<MessageResponse>> resolveObjection(@PathVariable String id, @PathVariable String workerId,
                                                                  @PathVariable String messageId,
                                                                  @RequestBody(required = false) ResolveRequest answer) {
        return ResponseEntity.ok(projectMessageService.resolve(id, workerId, messageId, answer == null ? null : answer.getText()));
    }

    // unread messages and open objections of each worker (for the workers table)
    @GetMapping("/{id}/messages/inbox")
    public ResponseEntity<List<WorkerInbox>> messagesInbox(@PathVariable String id) {
        return ResponseEntity.ok(projectMessageService.inbox(id));
    }

    // one worker's days; month "2026-12" = only that month
    @GetMapping("/{id}/attendance")
    public ResponseEntity<List<AttendanceResponse>> attendance(@PathVariable String id,
                                                               @RequestParam String workerId,
                                                               @RequestParam(required = false) String month) {
        return ResponseEntity.ok(projectAttendanceService.list(id, workerId, month));
    }

    // one day of one worker; the same day again replaces it
    @PutMapping("/{id}/attendance")
    public ResponseEntity<AttendanceResponse> saveDay(@PathVariable String id, @RequestBody AttendanceRequest day) {
        return ResponseEntity.ok(projectAttendanceService.save(id, day));
    }

    @DeleteMapping("/{id}/attendance/{attendanceId}")
    public ResponseEntity<Void> deleteDay(@PathVariable String id, @PathVariable String attendanceId) {
        projectAttendanceService.delete(id, attendanceId);
        return ResponseEntity.noContent().build();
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

    @GetMapping("/{id}/partners/{partnerId}/statement.pdf")
    public ResponseEntity<byte[]> partnerStatement(@PathVariable String id, @PathVariable String partnerId,
                                                   @RequestParam(defaultValue = "ar") String lang,
                                                   @RequestParam(defaultValue = "false") boolean receipts) {
        byte[] pdf = partnerStatementService.pdf(id, partnerId, lang, receipts);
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
    public ResponseEntity<byte[]> report(@PathVariable String id, @RequestParam(defaultValue = "ar") String lang,
                                         @RequestParam(defaultValue = "false") boolean receipts) {
        return pdf(projectReportService.reportPdf(id, lang, receipts), ProjectReportService.fileName(id, "project"));
    }

    private static ResponseEntity<byte[]> pdf(byte[] body, String fileName) {
        return ResponseEntity.ok()
                .contentType(MediaType.APPLICATION_PDF)
                .header(HttpHeaders.CONTENT_DISPOSITION, ContentDisposition.attachment().filename(fileName).build().toString())
                .body(body);
    }
}
