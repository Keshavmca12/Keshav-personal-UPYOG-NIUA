package org.egov.wf.web.models;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;

import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;

class ProcessInstanceSearchCriteriaCoverageTest {

  @Test
  void equalsBranchesAcrossFields() {
    ProcessInstanceSearchCriteria base = fullyPopulated();
    assertEquals(base, base);
    assertNotEquals(base, null);
    assertNotEquals(base, new Object());

    assertFieldDiff(base, c -> c.setTenantId("other"));
    assertFieldDiff(base, c -> c.setStatus(List.of("other")));
    assertFieldDiff(base, c -> c.setBusinessIds(List.of("other")));
    assertFieldDiff(base, c -> c.setAssignee("other"));
    assertFieldDiff(base, c -> c.setIds(List.of("other")));
    assertFieldDiff(base, c -> c.setHistory(Boolean.FALSE));
    assertFieldDiff(base, c -> c.setFromDate(9L));
    assertFieldDiff(base, c -> c.setToDate(9L));
    assertFieldDiff(base, c -> c.setOffset(9));
    assertFieldDiff(base, c -> c.setLimit(9));
    assertFieldDiff(base, c -> c.setBusinessService("other"));
    assertFieldDiff(base, c -> c.setModuleName("other"));
    assertFieldDiff(base, c -> c.setIsNearingSlaCount(Boolean.FALSE));
    assertFieldDiff(base, c -> c.setTenantSpecifiStatus(List.of("other")));
    assertFieldDiff(base, c -> c.setMultipleAssignees(List.of("other")));
    assertFieldDiff(base, c -> c.setStatesToIgnore(List.of("other")));
    assertFieldDiff(base, c -> c.setIsEscalatedCount(Boolean.FALSE));
    assertFieldDiff(base, c -> c.setIsAssignedToMeCount(Boolean.FALSE));
    assertFieldDiff(base, c -> c.setStatusesIrrespectiveOfTenant(List.of("other")));
    assertFieldDiff(base, c -> c.setSlotPercentageSlaLimit(9L));
  }

  private static void assertFieldDiff(ProcessInstanceSearchCriteria base, java.util.function.Consumer<ProcessInstanceSearchCriteria> change) {
    ProcessInstanceSearchCriteria other = fullyPopulated();
    change.accept(other);
    assertNotEquals(base, other);
    assertNotEquals(other, base);
  }

  private static ProcessInstanceSearchCriteria fullyPopulated() {
    ProcessInstanceSearchCriteria criteria = new ProcessInstanceSearchCriteria();
    criteria.setTenantId("pb");
    criteria.setStatus(new ArrayList<>(List.of("s")));
    criteria.setBusinessIds(new ArrayList<>(List.of("bid")));
    criteria.setAssignee("a");
    criteria.setIds(new ArrayList<>(List.of("id")));
    criteria.setHistory(true);
    criteria.setFromDate(1L);
    criteria.setToDate(2L);
    criteria.setOffset(0);
    criteria.setLimit(10);
    criteria.setBusinessService("bs");
    criteria.setModuleName("mod");
    criteria.setIsNearingSlaCount(true);
    criteria.setTenantSpecifiStatus(new ArrayList<>(List.of("t")));
    criteria.setMultipleAssignees(new ArrayList<>(List.of("m")));
    criteria.setStatesToIgnore(new ArrayList<>(List.of("i")));
    criteria.setIsEscalatedCount(true);
    criteria.setIsAssignedToMeCount(true);
    criteria.setStatusesIrrespectiveOfTenant(new ArrayList<>(List.of("x")));
    criteria.setSlotPercentageSlaLimit(3L);
    return criteria;
  }
}