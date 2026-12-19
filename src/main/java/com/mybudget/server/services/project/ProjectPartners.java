package com.mybudget.server.services.project;

import com.mybudget.server.dto.project.PartnerRequest;
import com.mybudget.server.modules.project.ProjectPartner;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

// Checks the partners list the user sends; throws IllegalArgumentException (400)
public final class ProjectPartners {

    public static final int MAX_PARTNERS = 20;
    public static final int NAME_MAX = 100;

    private ProjectPartners() {
    }

    // the partners to keep: names trimmed, a new id for a new partner, shares adding up to 100
    public static List<ProjectPartner> clean(List<PartnerRequest> requested) {
        List<PartnerRequest> list = requested == null ? List.of() : requested;
        if (list.size() > MAX_PARTNERS) {
            throw new IllegalArgumentException("At most " + MAX_PARTNERS + " partners");
        }
        List<ProjectPartner> partners = new ArrayList<>();
        Set<String> ids = new HashSet<>();
        double total = 0;
        for (PartnerRequest p : list) {
            String name = p.getName() == null ? "" : p.getName().trim();
            if (name.isEmpty()) throw new IllegalArgumentException("A partner needs a name");
            if (name.length() > NAME_MAX) throw new IllegalArgumentException("The partner's name is too long");
            Double share = p.getShare();
            if (share == null || share.isNaN() || share <= 0 || share > 100) {
                throw new IllegalArgumentException("A partner's share is between 0 and 100");
            }
            String id = p.getId() == null || p.getId().isBlank() ? UUID.randomUUID().toString() : p.getId().trim();
            if (!ids.add(id)) throw new IllegalArgumentException("The same partner twice");
            String accountId = p.getAccountId() == null || p.getAccountId().isBlank() ? null : p.getAccountId().trim();
            partners.add(new ProjectPartner(id, name, accountId, share));
            total += share;
        }
        NameRules.requireUnique(partners.stream().map(ProjectPartner::getName).toList());
        if (!partners.isEmpty() && Math.abs(total - 100) > 0.01) {
            throw new IllegalArgumentException("The shares must add up to 100");
        }
        return partners;
    }
}