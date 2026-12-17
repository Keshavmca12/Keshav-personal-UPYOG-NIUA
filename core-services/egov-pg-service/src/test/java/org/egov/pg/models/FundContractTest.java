package org.egov.pg.models;

import org.junit.Test;
import static org.junit.Assert.*;

public class FundContractTest {

    @Test
    public void coversAccessors() {
        FundContract obj = new FundContract();
        obj.getId();
        new FundContract("42").getId();
        FundContract.builder().id(1L).name("n").code("c").identifier('i').level(1L).active(true).build();
    }
}
