package com.mybudget.server.dto.project;

import java.util.List;

public record PartnerBalance(String id, String name, String accountId, double share, List<PartnerAmount> amounts) {
}