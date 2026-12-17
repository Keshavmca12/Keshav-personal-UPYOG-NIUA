package org.egov.infra.mdms.service.impl;

import org.egov.common.contract.request.RequestInfo;
import org.egov.common.contract.request.Role;
import org.egov.common.contract.request.User;
import org.egov.infra.mdms.config.ApplicationConfig;
import org.egov.infra.mdms.model.Config;
import org.egov.infra.mdms.model.ConfigSearchCriteria;
import org.egov.infra.mdms.repository.ConfigRepository;
import org.egov.infra.mdms.service.WorkflowService;
import org.egov.tracer.model.CustomException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/** Covers configuration lifecycle, workflow authorization, and search filtering. */
@ExtendWith(MockitoExtension.class)
class ConfigServiceImplTest {

    private static final String THEME_ID = "11111111-1111-4111-8111-111111111111";
    private static final String DRAFT_ID = "22222222-2222-4222-8222-222222222222";

    @Mock
    private ConfigRepository configRepository;
    @Mock
    private WorkflowService workflowService;
    @Mock
    private ApplicationConfig applicationConfig;

    private ConfigServiceImpl service;

    @BeforeEach
    void setUp() {
        service = new ConfigServiceImpl(configRepository, workflowService, applicationConfig);
    }

    /** Verifies the first theme receives defaults and is staged for workflow approval. */
    @Test
    void create_firstThemeForTenant_setsSystemDefaultAndPersists() {
        stubWorkflowDefaults();
        Config input = Config.builder()
                .tenantId("pg.citya")
                .configType("THEME")
                .themeType("LOGIN")
                .build();
        when(configRepository.existsConfig("pg.citya", "THEME", "PROD", "LOGIN")).thenReturn(false);
        when(workflowService.createWorkflow(any(), any())).thenReturn("wf-1");

        Config created = service.create(input, RequestInfo.builder().build());

        assertThat(created.getThemeName()).isEqualTo("System Default");
        assertThat(created.getStatus()).isEqualTo("PENDING");
        assertThat(created.getIsActive()).isFalse();
        assertThat(created.getId()).isNotBlank();
        assertThat(created.getWorkflowId()).isEqualTo("wf-1");
        assertThat(created.getBusinessService()).isEqualTo("CONFIG");
        assertThat(created.getModule()).isEqualTo("MDMS");
        verify(configRepository).createStaging(created);
    }

    /** Verifies duplicate theme names are rejected. */
    @Test
    void create_duplicateThemeName_throwsCustomException() {
        stubWorkflowDefaults();
        Config input = Config.builder()
                .tenantId("pg.citya")
                .configType("THEME")
                .themeType("LOGIN")
                .themeName("City Theme")
                .build();
        when(configRepository.existsConfig("pg.citya", "THEME", "PROD", "LOGIN")).thenReturn(true);
        when(configRepository.existsConfigName("pg.citya", "THEME", "PROD", "LOGIN", "City Theme"))
                .thenReturn(true);

        assertThatThrownBy(() -> service.create(input, RequestInfo.builder().build()))
                .isInstanceOf(CustomException.class)
                .hasMessageContaining("Theme name already exists");
    }

    /** Verifies non-draft configurations cannot be edited or sent to workflow. */
    @Test
    void update_nonDraftRecordIsRejectedBeforeWorkflow() {
        Config request = Config.builder()
                .id(THEME_ID)
                .tenantId("pg.citya")
                .configType("THEME")
                .themeType("LOGIN")
                .themeName("City Theme")
                .build();
        when(configRepository.findByIdAndTenantId(THEME_ID, "pg.citya"))
                .thenReturn(Config.builder()
                        .id(THEME_ID)
                        .tenantId("pg.citya")
                        .configType("THEME")
                        .themeType("LOGIN")
                        .environment("PROD")
                        .status("PENDING")
                        .build());

        assertThatThrownBy(() -> service.update(request, RequestInfo.builder().build()))
                .isInstanceOf(CustomException.class)
                .hasMessageContaining("Only a DRAFT configuration can be updated");
        verify(workflowService, never()).createWorkflow(any(), any());
    }

    /** Verifies draft edits retain creator metadata and start the requested workflow. */
    @Test
    void update_existingDraftChecksScopeBeforeStartingWorkflow() {
        Config stored = Config.builder()
                .id(DRAFT_ID)
                .tenantId("pg.citya")
                .configType("FORM")
                .environment("PROD")
                .businessService("CONFIG")
                .module("MDMS")
                .status("DRAFT")
                .createdBy("creator")
                .createdTime(1L)
                .build();
        Config request = Config.builder()
                .id(DRAFT_ID)
                .tenantId("pg.citya")
                .configType("FORM")
                .build();
        when(configRepository.findByIdAndTenantId(DRAFT_ID, "pg.citya")).thenReturn(stored);
        when(workflowService.createWorkflow(any(), any())).thenReturn("wf-2");

        Config updated = service.update(request, RequestInfo.builder().build(), "PUBLISH");

        assertThat(updated.getStatus()).isEqualTo("PENDING");
        assertThat(updated.getCreatedBy()).isEqualTo("creator");
        assertThat(updated.getCreatedTime()).isEqualTo(1L);
        verify(workflowService).createWorkflow(org.mockito.ArgumentMatchers.same(updated), any());
        verify(configRepository).updateDraft(updated);
    }

    /** Verifies workflow transitions use persisted configuration fields, not client values. */
    @Test
    void updateWorkflowStatus_usesStoredConfigInsteadOfRequestFields() {
        Config stored = Config.builder()
                .id(THEME_ID)
                .tenantId("pg.citya")
                .configType("THEME")
                .themeType("LOGIN")
                .environment("PROD")
                .businessService("THEME_CONFIG")
                .module("MDMS")
                .status("PENDING")
                .build();
        Config request = Config.builder()
                .id(THEME_ID)
                .tenantId("pg.citya")
                .configType("FORM")
                .themeType("SPOOFED")
                .environment("STAGING")
                .businessService("OTHER")
                .module("OTHER")
                .build();
        when(configRepository.findByIdAndTenantId(THEME_ID, "pg.citya")).thenReturn(stored);
        when(workflowService.transitionWorkflow(any(), any(), any())).thenReturn("wf-3");

        Config result = service.updateWorkflowStatus(request, "APPROVE", RequestInfo.builder().build());

        ArgumentCaptor<Config> configCaptor = ArgumentCaptor.forClass(Config.class);
        verify(workflowService).transitionWorkflow(configCaptor.capture(), any(), org.mockito.ArgumentMatchers.eq("APPROVE"));
        assertThat(configCaptor.getValue().getConfigType()).isEqualTo("THEME");
        assertThat(configCaptor.getValue().getThemeType()).isEqualTo("LOGIN");
        assertThat(configCaptor.getValue().getEnvironment()).isEqualTo("PROD");
        assertThat(configCaptor.getValue().getBusinessService()).isEqualTo("THEME_CONFIG");
        assertThat(result.getStatus()).isEqualTo("APPROVED");
        verify(configRepository).update(result, "APPROVE");
    }

    /** Verifies workflow actions are rejected unless the configuration is pending. */
    @Test
    void updateWorkflowStatus_rejectsNonPendingWorkflowActions() {
        when(configRepository.findByIdAndTenantId(THEME_ID, "pg.citya"))
                .thenReturn(Config.builder()
                        .id(THEME_ID)
                        .tenantId("pg.citya")
                        .configType("THEME")
                        .status("APPROVED")
                        .build());

        assertThatThrownBy(() -> service.updateWorkflowStatus(
                Config.builder().id(THEME_ID).tenantId("pg.citya").build(),
                "REJECT",
                RequestInfo.builder().build()))
                .isInstanceOf(CustomException.class)
                .hasMessageContaining("Only a PENDING configuration");
        verify(workflowService, never()).transitionWorkflow(any(), any(), any());
    }

    /** Verifies deployment is restricted to users with the configuration-admin role. */
    @Test
    void updateWorkflowStatus_requiresConfigAdminForDeployment() {
        when(configRepository.findByIdAndTenantId(THEME_ID, "pg.citya"))
                .thenReturn(Config.builder()
                        .id(THEME_ID)
                        .tenantId("pg.citya")
                        .configType("THEME")
                        .status("APPROVED")
                        .build());

        assertThatThrownBy(() -> service.updateWorkflowStatus(
                Config.builder().id(THEME_ID).tenantId("pg.citya").build(),
                "DEPLOY",
                RequestInfo.builder().build()))
                .isInstanceOf(CustomException.class)
                .hasMessageContaining("CONFIG_ADMIN");
        verify(configRepository, never()).deployConfig(any());
    }

    /** Verifies non-admin searches are restricted to deployed configurations. */
    @Test
    void search_appliesDeployedOnlyFilterForNonAdmins() {
        ConfigSearchCriteria criteria = ConfigSearchCriteria.builder()
                .tenantId("pg.citya")
                .configType("FORM")
                .environment("PROD")
                .businessService("CONFIG")
                .module("MDMS")
                .isActive(false)
                .offset(0)
                .limit(25)
                .build();
        service.search(criteria, RequestInfo.builder().build());

        ArgumentCaptor<ConfigSearchCriteria> captor = ArgumentCaptor.forClass(ConfigSearchCriteria.class);
        verify(configRepository).search(captor.capture());
        assertThat(captor.getValue().getStatus()).isEqualTo("DEPLOYED");
    }

    /** Verifies configuration administrators can search across all statuses. */
    @Test
    void search_allowsConfigAdminToSearchAllStatuses() {
        ConfigSearchCriteria criteria = ConfigSearchCriteria.builder()
                .tenantId("pg.citya")
                .configType("FORM")
                .environment("PROD")
                .offset(0)
                .limit(25)
                .build();
        service.search(criteria, adminRequestInfo());

        verify(configRepository).search(criteria);
    }

    private static RequestInfo adminRequestInfo() {
        return RequestInfo.builder()
                .userInfo(User.builder()
                        .uuid("admin")
                        .roles(List.of(Role.builder().code("CONFIG_ADMIN").build()))
                        .build())
                .build();
    }

    @Test
    void updateWorkflowStatus_adminDeploysApprovedTheme() {
        Config stored = Config.builder()
                .id(THEME_ID)
                .tenantId("pg.citya")
                .configType("THEME")
                .environment("PROD")
                .status("APPROVED")
                .build();
        when(configRepository.findByIdAndTenantId(THEME_ID, "pg.citya")).thenReturn(stored);

        Config result = service.updateWorkflowStatus(
                Config.builder().id(THEME_ID).tenantId("pg.citya").build(),
                "DEPLOY",
                adminRequestInfo());

        verify(configRepository).deployConfig(stored);
        assertThat(result.getStatus()).isEqualTo("DEPLOYED");
        assertThat(result.getIsActive()).isTrue();
    }

    @Test
    void updateWorkflowStatus_adminSetsDefaultOnApprovedTheme() {
        Config stored = Config.builder()
                .id(THEME_ID)
                .tenantId("pg.citya")
                .configType("THEME")
                .environment("PROD")
                .status("APPROVED")
                .build();
        when(configRepository.findByIdAndTenantId(THEME_ID, "pg.citya")).thenReturn(stored);

        Config result = service.updateWorkflowStatus(
                Config.builder().id(THEME_ID).tenantId("pg.citya").build(),
                "SET_DEFAULT",
                adminRequestInfo());

        verify(configRepository).setDefaultConfig(stored);
        assertThat(result.getStatus()).isEqualTo("DEPLOYED");
        assertThat(result.getIsActive()).isTrue();
    }

    @Test
    void updateWorkflowStatus_adminDeactivatesDeployedForm() {
        Config stored = Config.builder()
                .id(THEME_ID)
                .tenantId("pg.citya")
                .configType("FORM")
                .environment("PROD")
                .status("DEPLOYED")
                .build();
        when(configRepository.findByIdAndTenantId(THEME_ID, "pg.citya")).thenReturn(stored);

        Config result = service.updateWorkflowStatus(
                Config.builder().id(THEME_ID).tenantId("pg.citya").build(),
                "DEACTIVATE",
                adminRequestInfo());

        verify(configRepository).setFormActive(stored, false);
        assertThat(result.getIsActive()).isFalse();
    }

    @Test
    void updateWorkflowStatus_rejectPendingConfiguration() {
        Config stored = Config.builder()
                .id(THEME_ID)
                .tenantId("pg.citya")
                .configType("THEME")
                .status("PENDING")
                .build();
        when(configRepository.findByIdAndTenantId(THEME_ID, "pg.citya")).thenReturn(stored);
        when(workflowService.transitionWorkflow(any(), any(), any())).thenReturn("wf-4");

        Config result = service.updateWorkflowStatus(
                Config.builder().id(THEME_ID).tenantId("pg.citya").build(),
                "REJECT",
                RequestInfo.builder().build());

        assertThat(result.getStatus()).isEqualTo("REJECTED");
        assertThat(result.getIsActive()).isFalse();
    }

    @Test
    void create_draftActionSkipsWorkflow() {
        stubWorkflowDefaults();
        Config input = Config.builder()
                .tenantId("pg.citya")
                .configType("FORM")
                .build();

        Config created = service.create(input, RequestInfo.builder().build(), "DRAFT");

        assertThat(created.getStatus()).isEqualTo("DRAFT");
        verify(workflowService, never()).createWorkflow(any(), any());
        verify(configRepository).createStaging(created);
    }

    @Test
    void search_rejectsInvalidPaging() {
        ConfigSearchCriteria criteria = ConfigSearchCriteria.builder()
                .tenantId("pg.citya")
                .configType("FORM")
                .offset(-1)
                .limit(25)
                .build();

        assertThatThrownBy(() -> service.search(criteria, RequestInfo.builder().build()))
                .isInstanceOf(CustomException.class);
    }

    private void stubWorkflowDefaults() {
        when(applicationConfig.getConfigBusinessService()).thenReturn("CONFIG");
        when(applicationConfig.getConfigWorkflowModule()).thenReturn("MDMS");
    }
}
