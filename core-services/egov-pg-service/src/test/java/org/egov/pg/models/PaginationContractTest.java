package org.egov.pg.models;

import org.junit.Test;

import static junit.framework.TestCase.assertEquals;

public class PaginationContractTest {

    @Test
    public void copyConstructorFromPaginationTest() {
        Pagination<String> page = new Pagination<>();
        page.setPageSize(25);
        page.setCurrentPage(2);
        page.setOffset(50);
        page.setTotalPages(4);
        page.setTotalResults(100);

        PaginationContract contract = new PaginationContract(page);
        assertEquals(Integer.valueOf(25), contract.getPageSize());
        assertEquals(Integer.valueOf(2), contract.getCurrentPage());
        assertEquals(Integer.valueOf(50), contract.getOffset());
        assertEquals(Integer.valueOf(4), contract.getTotalPages());
        assertEquals(Integer.valueOf(100), contract.getTotalResults());
    }
}