package org.egov.pg.models;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.mockito.junit.MockitoJUnitRunner;
import static org.junit.Assert.*;

@RunWith(MockitoJUnitRunner.class)
public class PaginationContractTest {

    @Test
    public void testNoArgsConstructorAndSetters() {
        PaginationContract obj = new PaginationContract();
        obj.setCurrentPage(1);
        obj.setOffset(0);
        obj.setPageSize(100);
        obj.setTotalPages(5);
        obj.setTotalResults(500);
        assertEquals(Integer.valueOf(1), obj.getCurrentPage());
        assertEquals(Integer.valueOf(500), obj.getTotalResults());
    }

    @Test
    public void testCopyConstructorFromPagination() {
        Pagination<String> page = new Pagination<>();
        page.setCurrentPage(2);
        page.setOffset(10);
        page.setPageSize(50);
        page.setTotalPages(3);
        page.setTotalResults(120);
        PaginationContract contract = new PaginationContract(page);
        assertEquals(page.getCurrentPage(), contract.getCurrentPage());
        assertEquals(page.getTotalResults(), contract.getTotalResults());
    }

}
