package org.egov.pg.models;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.mockito.junit.MockitoJUnitRunner;
import static org.junit.Assert.*;

@RunWith(MockitoJUnitRunner.class)
public class BankTest {

    @Test
    public void testInstantiation() {
        Bank bank = new Bank();
        bank.setId(1L);
        bank.setCode("HDFC");
        bank.setName("HDFC Bank");
        bank.setDescription("desc");
        bank.setActive(true);
        bank.setType("PRIVATE");
        assertEquals(Long.valueOf(1L), bank.getId());
        assertEquals("HDFC", bank.getCode());
        assertEquals("HDFC Bank", bank.getName());
        assertNotNull(bank.toString());
    }

}
