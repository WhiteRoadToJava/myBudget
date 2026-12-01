package com.mybudget.server.controllers;

import com.mybudget.server.dto.project.PartnerRequest;
import com.mybudget.server.dto.project.ProjectRequest;
import com.mybudget.server.dto.project.ProjectResponse;
import com.mybudget.server.services.project.PartnerStatementService;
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
}