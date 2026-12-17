package org.egov.pg.models;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.mockito.junit.MockitoJUnitRunner;
import static org.junit.Assert.*;

@RunWith(MockitoJUnitRunner.class)
public class BankContractTest {

    @Test
    public void testBuilderGettersAndSetters() {
        BankContract built = BankContract.builder()
                .code("test")
                .description("test")
                .type("test")
                .active(true)
                .id(1L)
                .build();
        assertNotNull(built);
        assertEquals("test", built.getCode());
        built.setCode("test");
    }

    @Test
    public void coversAdditionalConstructors() {
        assertEquals(Long.valueOf(5L), new BankContract("5").getId());
        Bank bank = new Bank();
        bank.setId(1L);
        bank.setCode("c");
        bank.setName("n");
        bank.setType("t");
        bank.setActive(true);
        BankContract fromBank = new BankContract(bank);
        assertEquals(bank.getCode(), fromBank.getCode());
        assertEquals(bank.getName(), fromBank.getName());
    }

}
