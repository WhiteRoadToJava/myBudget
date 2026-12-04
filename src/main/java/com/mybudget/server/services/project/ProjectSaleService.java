package com.mybudget.server.services.project;

import com.mybudget.server.dto.project.SaleRequest;
import com.mybudget.server.dto.project.SaleResponse;
import com.mybudget.server.exeptions.ResourceNotFoundException;
import com.mybudget.server.modules.project.Project;
import com.mybudget.server.modules.project.ProjectItem;
import com.mybudget.server.modules.project.ProjectSale;
import com.mybudget.server.modules.User;
import com.mybudget.server.modules.enums.ProjectStatus;
import com.mybudget.server.repositories.ProjectRepository;
import com.mybudget.server.repositories.ProjectSaleRepository;
import com.mybudget.server.services.currency.CurrencyCatalog;
import com.mybudget.server.util.Quotas;
import com.mybudget.server.util.UserUtils;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.util.List;

// Sale lines of a project: what each client owes. They move no money (the money comes as
// incomes linked to the client), so they can be changed and deleted freely while the project is open.
@Service
@RequiredArgsConstructor
public class ProjectSaleService {
    private final ProjectRepository projectRepository;
    private final ProjectSaleRepository saleRepository;
    private final CurrencyCatalog currencyCatalog;
    private final UserUtils userUtils;

    // newest first
    public List<SaleResponse> list(String projectId) {
        User user = userUtils.getCurrentAuthenticatedUser();
        owned(projectId, user);
        return saleRepository.findByUserAndProjectIdOrderByDateDesc(user, projectId).stream()
                .map(ProjectSaleService::toResponse).toList();
    }

    public SaleResponse create(String projectId, SaleRequest request) {
        User user = userUtils.getCurrentAuthenticatedUser();
        Project project = open(projectId, user);
        Quotas.checkRoom("sales", saleRepository.countByUserAndProjectId(user, projectId), Quotas.SALES);
        ProjectSale sale = new ProjectSale();
        sale.setUser(user);
        sale.setProjectId(projectId);
        fill(sale, project, request);
        return toResponse(saleRepository.save(sale));
    }

    public SaleResponse update(String projectId, String saleId, SaleRequest request) {
        User user = userUtils.getCurrentAuthenticatedUser();
        Project project = open(projectId, user);
        ProjectSale sale = ownedSale(projectId, saleId, user);
        fill(sale, project, request);
        return toResponse(saleRepository.save(sale));
    }

    public void delete(String projectId, String saleId) {
        User user = userUtils.getCurrentAuthenticatedUser();
        open(projectId, user);
        saleRepository.delete(ownedSale(projectId, saleId, user));
    }

    private void fill(ProjectSale sale, Project project, SaleRequest request) {
        ProjectItem item = null;
        if (request.getItemId() != null && !request.getItemId().isBlank()) {
            String itemId = request.getItemId().trim();
            item = project.getItems() == null ? null : project.getItems().stream()
                    .filter(i -> itemId.equals(i.getId())).findFirst().orElse(null);
            if (item == null) throw new IllegalArgumentException("Unknown item");
        }
        String clientId = request.getClientId() == null ? null : request.getClientId().trim();
        boolean knownClient = clientId != null && project.getClients() != null
                && project.getClients().stream().anyMatch(c -> clientId.equals(c.getId()));
        if (clientId != null && !clientId.isEmpty() && !knownClient) throw new IllegalArgumentException("Unknown client");
        SaleRules.fill(sale, request, item, LocalDate.now());
        sale.setCurrency(currencyCatalog.requireEnabled(sale.getCurrency()));
    }

    private Project owned(String projectId, User user) {
        return projectRepository.findByIdAndUser(projectId, user)
                .orElseThrow(() -> new ResourceNotFoundException("Project not found"));
    }

    // a closed project keeps its numbers: reopen it to change its sales
    private Project open(String projectId, User user) {
        Project project = owned(projectId, user);
        if (project.getStatus() == ProjectStatus.CLOSED) throw new IllegalArgumentException("The project is closed");
        return project;
    }

    private ProjectSale ownedSale(String projectId, String saleId, User user) {
        return saleRepository.findByIdAndUser(saleId, user)
                .filter(s -> projectId.equals(s.getProjectId()))
                .orElseThrow(() -> new ResourceNotFoundException("Sale not found"));
    }

    private static SaleResponse toResponse(ProjectSale s) {
        return new SaleResponse(s.getId(), s.getClientId(), s.getItemId(), s.getDescription(), s.getDate(),
                s.getQuantity(), s.getUnitPrice(), s.getAmount(), s.getCurrency(), s.getNote());
    }
}