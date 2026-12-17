package org.egov.tenant.persistence.repository;

import org.egov.tenant.domain.model.City;
import org.egov.tenant.domain.model.Tenant;
import org.egov.tenant.domain.model.TenantSearchCriteria;
import org.egov.tenant.persistence.entity.TenantColumnNames;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.dao.DataAccessException;
import org.springframework.jdbc.core.ResultSetExtractor;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.test.context.jdbc.Sql;
import org.springframework.test.context.junit4.SpringRunner;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static java.util.Arrays.asList;
import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.Assert.assertEquals;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@RunWith(SpringRunner.class)
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.NONE)
public class TenantRepositoryTest {
    private static final List<String> TENANT_CODES = asList("AP.KURNOOL");

    @MockBean
    private CityRepository cityRepository;

    @Autowired
    private NamedParameterJdbcTemplate namedParameterJdbcTemplate;

    private TenantRepository tenantRepository;

    @Before
    public void setUp() {
        tenantRepository = new TenantRepository(cityRepository, namedParameterJdbcTemplate);
    }

    @Test
    @Sql(scripts = {"/sql/clearCity.sql", "/sql/clearTenant.sql", "/sql/insertTenantData.sql", "/sql/updateTenantData.sql"})
    public void test_should_retrieve_tenant() {
        TenantSearchCriteria tenantSearchCriteria = TenantSearchCriteria.builder()
            .tenantCodes(TENANT_CODES)
            .build();

        City guntoorCity = City.builder().id(1L).build();
        City kurnoolCity = City.builder().id(2L).build();

        when(cityRepository.find("AP.KURNOOL")).thenReturn(kurnoolCity);
        when(cityRepository.find("AP.GUNTOOR")).thenReturn(guntoorCity);

        List<Tenant> tenants = tenantRepository.find(tenantSearchCriteria);

        assertThat(tenants).hasSize(1);
    }

    @Test
    @Sql(scripts = {"/sql/clearCity.sql", "/sql/clearTenant.sql", "/sql/insertTenantData.sql", "/sql/updateTenantData.sql"})
    public void test_should_return_all_tenants() {
        TenantSearchCriteria tenantSearchCriteria = TenantSearchCriteria.builder()
            .tenantCodes(null)
            .build();
        City kurnoolCity = City.builder().id(2L).build();
        City guntoorCity = City.builder().id(1L).build();
        when(cityRepository.find("AP.GUNTOOR")).thenReturn(guntoorCity);
        when(cityRepository.find("AP.KURNOOL")).thenReturn(kurnoolCity);

        List<Tenant> tenants = tenantRepository.find(tenantSearchCriteria);

        assertThat(tenants).hasSize(2);
    }

    @Test
    @Sql(scripts = {"/sql/clearCity.sql", "/sql/clearTenant.sql", "/sql/insertTenantData.sql"})
    public void test_should_return_count_of_tenants_with_given_tenantCode_matching() {
        Long count = tenantRepository.isTenantPresent("AP.KURNOOL");
        assertThat(count).isEqualTo(1L);
    }

    @Test
    @Sql(scripts = {"/sql/clearCity.sql", "/sql/clearTenant.sql", "/sql/insertTenantData.sql"})
    public void test_should_return_zero_when_tenant_does_not_exist_for_the_given_tenantCode() {
        Long count = tenantRepository.isTenantPresent("NON.EXISTENT");
        assertThat(count).isZero();
    }

    @Test
    @Sql(scripts = {"/sql/clearCity.sql", "/sql/clearTenant.sql"})
    public void test_should_save_tenant() {
        City city = City.builder().id(1L).build();

        Tenant tenant = Tenant.builder()
            .code("AP.KURNOOL")
            .name("kurnool")
            .description("description")
            .domainUrl("http://egov.ap.gov.in/kurnool")
            .logoId("d45d7118-2013-11e7-93ae-92361f002671")
            .imageId("8716872c-cd50-4fbb-a0d6-722e6bc9c143")
            .type("CITY")
            .twitterUrl("twitterUrl")
            .facebookUrl("faceBookUrl")
            .emailId("email")
            .address("address")
            .contactNumber("contactNumber")
            .helpLineNumber("helpLineNumber")
            .city(city)
            .build();

        tenantRepository.save(tenant);

        List<Map<String, Object>> result = namedParameterJdbcTemplate.query("SELECT * FROM tenant", new TenantResultExtractor());
        Map<String, Object> row = result.get(0);
        assertThat(row).containsEntry(TenantColumnNames.id, 1L);
        assertThat(row).containsEntry(TenantColumnNames.code, "AP.KURNOOL");
        assertThat(row).containsEntry(TenantColumnNames.name, "kurnool");
        assertThat(row).containsEntry(TenantColumnNames.description, "description");
        assertThat(row).containsEntry(TenantColumnNames.domainUrl, "http://egov.ap.gov.in/kurnool");
        assertThat(row).containsEntry(TenantColumnNames.logoId, "d45d7118-2013-11e7-93ae-92361f002671");
        assertThat(row).containsEntry(TenantColumnNames.imageId, "8716872c-cd50-4fbb-a0d6-722e6bc9c143");
        assertThat(row).containsEntry(TenantColumnNames.type, "CITY");
        assertThat(row).containsEntry(TenantColumnNames.createdBy, 1L);
        assertThat(row.get(TenantColumnNames.createdDate)).isNotNull();
        assertThat(row).containsEntry(TenantColumnNames.lastModifiedBy, 1L);
        assertThat(row.get(TenantColumnNames.lastModifiedDate)).isNotNull();
        assertThat(row.get(TenantColumnNames.twitterUrl)).isNotNull();
        assertThat(row.get(TenantColumnNames.facebookUrl)).isNotNull();
        assertThat(row.get(TenantColumnNames.emailId)).isNotNull();
        assertThat(row).containsEntry(TenantColumnNames.address, "address");
        assertThat(row).containsEntry(TenantColumnNames.contactNumber, "contactNumber");
        assertThat(row).containsEntry(TenantColumnNames.helplineNumber, "helpLineNumber");

        verify(cityRepository).save(city, "AP.KURNOOL");
    }

    class TenantResultExtractor implements ResultSetExtractor<List<Map<String, Object>>> {
        @Override
        public List<Map<String, Object>> extractData(ResultSet resultSet) throws SQLException, DataAccessException {
            List<Map<String, Object>> rows = new ArrayList<>();
            while (resultSet.next()) {
                Map<String, Object> row = new HashMap<>();
                row.put(TenantColumnNames.id, resultSet.getLong(TenantColumnNames.id));
                row.put(TenantColumnNames.code, resultSet.getString(TenantColumnNames.code));
                row.put(TenantColumnNames.name, resultSet.getString(TenantColumnNames.name));
                row.put(TenantColumnNames.description, resultSet.getString(TenantColumnNames.description));
                row.put(TenantColumnNames.domainUrl, resultSet.getString(TenantColumnNames.domainUrl));
                row.put(TenantColumnNames.logoId, resultSet.getString(TenantColumnNames.logoId));
                row.put(TenantColumnNames.imageId, resultSet.getString(TenantColumnNames.imageId));
                row.put(TenantColumnNames.type, resultSet.getString(TenantColumnNames.type));
                row.put(TenantColumnNames.createdBy, resultSet.getLong(TenantColumnNames.createdBy));
                row.put(TenantColumnNames.createdDate, resultSet.getString(TenantColumnNames.createdDate));
                row.put(TenantColumnNames.lastModifiedBy, resultSet.getLong(TenantColumnNames.lastModifiedBy));
                row.put(TenantColumnNames.lastModifiedDate, resultSet.getString(TenantColumnNames.lastModifiedDate));
                row.put(TenantColumnNames.twitterUrl, resultSet.getString(TenantColumnNames.twitterUrl));
                row.put(TenantColumnNames.facebookUrl, resultSet.getString(TenantColumnNames.facebookUrl));
                row.put(TenantColumnNames.emailId, resultSet.getString(TenantColumnNames.emailId));
                row.put(TenantColumnNames.address, resultSet.getString(TenantColumnNames.address));
                row.put(TenantColumnNames.contactNumber, resultSet.getString(TenantColumnNames.contactNumber));
                row.put(TenantColumnNames.helplineNumber, resultSet.getString(TenantColumnNames.helplineNumber));
                rows.add(row);
            }
            return rows;
        }
    }

    @Test
    @Sql(scripts = {"/sql/clearCity.sql", "/sql/clearTenant.sql", "/sql/insertTenantData.sql"})
    public void test_should_update_tenant() {
        City city = City.builder().id(1L).build();

        Tenant expected = Tenant.builder()
            .code("AP.KURNOOL")
            .name("kurnool")
            .description("descrdsfghjkliption")
            .domainUrl("http://egov.ap.gov.in/kurnool")
            .logoId("d45d7118-2013-11e7-93ae-92361f002671")
            .imageId("8716872c-cd50-4fbb-a0d6-722e6bc9c143")
            .type("CITY")
            .twitterUrl("twitterUrl")
            .facebookUrl("faceBookUrl")
            .emailId("email")
            .address("address")
            .contactNumber("contactNumber")
            .helpLineNumber("helpLineNumber")
            .city(city)
            .build();

        Tenant actual = tenantRepository.update(expected);
        assertEquals(expected, actual);
    }
}