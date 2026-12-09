package com.mybudget.server.services.project;

import com.mybudget.server.dto.project.SettlementRequest;
import com.mybudget.server.dto.project.SettlementResponse;
import com.mybudget.server.exeptions.ResourceNotFoundException;
import com.mybudget.server.modules.User;
import com.mybudget.server.modules.enums.ProjectStatus;
import com.mybudget.server.modules.project.Project;
import com.mybudget.server.modules.project.ProjectPartner;
import com.mybudget.server.modules.project.ProjectSettlement;
import com.mybudget.server.repositories.ProjectRepository;
import com.mybudget.server.repositories.ProjectSettlementRepository;
import com.mybudget.server.repositories.TransferRepository;
import com.mybudget.server.services.currency.CurrencyCatalog;
import com.mybudget.server.util.Quotas;
import com.mybudget.server.util.UserUtils;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

// Settlements between the partners of a project (one paid another). Like sale lines they move
// no money of the user's accounts, so they can be deleted freely while the project is open.
@Service
@RequiredArgsConstructor
public class ProjectSettlementService {
    private final ProjectRepository projectRepository;
    private final ProjectSettlementRepository settlementRepository;
    private final TransferRepository transferRepository;
    private final CurrencyCatalog currencyCatalog;
    private final UserUtils userUtils;

    // newest first
    public List<SettlementResponse> list(String projectId) {
        User user = userUtils.getCurrentAuthenticatedUser();
        owned(projectId, user);
        return settlementRepository.findByUserAndProjectIdOrderByDateDesc(user, projectId).stream()
                .map(ProjectSettlementService::toResponse).toList();
    }

    public SettlementResponse create(String projectId, SettlementRequest request) {
        User user = userUtils.getCurrentAuthenticatedUser();
        Project project = open(projectId, user);
        Quotas.checkRoom("settlements", settlementRepository.countByUserAndProjectId(user, projectId), Quotas.SETTLEMENTS);
        ProjectSettlement settlement = new ProjectSettlement();
        settlement.setUser(user);
        settlement.setProjectId(projectId);
        Set<String> partnerIds = project.getPartners() == null ? Set.of()
                : project.getPartners().stream().map(ProjectPartner::getId).collect(Collectors.toSet());
        SettlementRules.fill(settlement, request, partnerIds, LocalDate.now());
        settlement.setCurrency(currencyCatalog.requireEnabled(settlement.getCurrency()));
        if (settlement.getTransferId() != null) {
            boolean ownsTransfer = transferRepository.findById(settlement.getTransferId())
                    .map(t -> t.getUser() != null && user.getId().equals(t.getUser().getId()))
                    .orElse(false);
            if (!ownsTransfer) throw new IllegalArgumentException("Unknown transfer");
        }
        return toResponse(settlementRepository.save(settlement));
    }

    public void delete(String projectId, String settlementId) {
        User user = userUtils.getCurrentAuthenticatedUser();
        open(projectId, user);
        ProjectSettlement settlement = settlementRepository.findByIdAndUser(settlementId, user)
                .filter(s -> projectId.equals(s.getProjectId()))
                .orElseThrow(() -> new ResourceNotFoundException("Settlement not found"));
        settlementRepository.delete(settlement);
    }

    private Project owned(String projectId, User user) {
        return projectRepository.findByIdAndUser(projectId, user)
                .orElseThrow(() -> new ResourceNotFoundException("Project not found"));
    }

    // a closed project keeps its numbers: reopen it to change them
    private Project open(String projectId, User user) {
        Project project = owned(projectId, user);
        if (project.getStatus() == ProjectStatus.CLOSED) throw new IllegalArgumentException("The project is closed");
        return project;
    }

    static SettlementResponse toResponse(ProjectSettlement s) {
        return new SettlementResponse(s.getId(), s.getFromPartnerId(), s.getToPartnerId(), s.getAmount(),
                s.getCurrency(), s.getDate(), s.getNote(), s.getTransferId());
    }
}
