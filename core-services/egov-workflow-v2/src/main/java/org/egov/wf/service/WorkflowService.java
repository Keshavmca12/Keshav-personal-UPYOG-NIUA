package org.egov.wf.service;

import org.egov.common.contract.request.RequestInfo;
import org.egov.tracer.model.CustomException;
import org.egov.wf.config.WorkflowConfig;
import org.egov.wf.repository.WorKflowRepository;
import org.egov.wf.util.WorkflowConstants;
import org.egov.wf.util.WorkflowUtil;
import org.egov.wf.validator.WorkflowValidator;
import org.egov.wf.web.models.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.util.CollectionUtils;
import org.springframework.util.ObjectUtils;

import static java.util.Objects.isNull;

import java.util.*;
@SuppressWarnings({"java:S1068", "java:S1128", "java:S1172", "java:S125", "java:S1481", "java:S1854", "java:S3740", "java:S5411", "java:S6813"})

@Service
public class WorkflowService {

    private WorkflowConfig config;
    private TransitionService transitionService;
    private EnrichmentService enrichmentService;
    private WorkflowValidator workflowValidator;
    private StatusUpdateService statusUpdateService;
    private WorKflowRepository workflowRepository;
    private WorkflowUtil util;

    @Autowired private MDMSService mdmsService;
    @Autowired private BusinessMasterService businessMasterService;

    @Autowired
    public WorkflowService(WorkflowConfig config, TransitionService transitionService,
            EnrichmentService enrichmentService, WorkflowValidator workflowValidator,
            StatusUpdateService statusUpdateService, WorKflowRepository workflowRepository,
            WorkflowUtil util) {
        this.config = config;
        this.transitionService = transitionService;
        this.enrichmentService = enrichmentService;
        this.workflowValidator = workflowValidator;
        this.statusUpdateService = statusUpdateService;
        this.workflowRepository = workflowRepository;
        this.util = util;
    }

    public List<ProcessInstance> transition(ProcessInstanceRequest request) {
        RequestInfo requestInfo = request.getRequestInfo();
        List<ProcessStateAndAction> processStateAndActions = transitionService.getProcessStateAndActions(request.getProcessInstances(), true);
        enrichmentService.enrichProcessRequest(requestInfo, processStateAndActions);
        workflowValidator.validateRequest(requestInfo, processStateAndActions);
        statusUpdateService.updateStatus(requestInfo, processStateAndActions);
        return request.getProcessInstances();
    }

    public List<ProcessInstance> search(RequestInfo requestInfo, ProcessInstanceSearchCriteria criteria) {
        List<ProcessInstance> processInstances = criteria.isNull()
                ? getUserBasedProcessInstances(requestInfo, criteria)
                : workflowRepository.getProcessInstances(criteria);
        if (CollectionUtils.isEmpty(processInstances)) {
            return processInstances;
        }
        enrichmentService.enrichUsersFromSearch(requestInfo, processInstances);
        enrichmentService.enrichNextActionForSearch(requestInfo, processInstances);
        enrichmentService.enrichAndUpdateSlaForSearch(processInstances);
        return processInstances;
    }

    public Integer count(RequestInfo requestInfo, ProcessInstanceSearchCriteria criteria) {
        if (Boolean.TRUE.equals(criteria.getIsNearingSlaCount())) {
            if (ObjectUtils.isEmpty(criteria.getBusinessService())) {
                throw new CustomException("EG_WF_BUSINESSSRV_ERR", "Providing business service is mandatory for nearing escalation count");
            }
            Integer slotPercentage = mdmsService.fetchSlotPercentageForNearingSla(requestInfo);
            Long maxBusinessServiceSla = businessMasterService.getMaxBusinessServiceSla(criteria);
            criteria.setSlotPercentageSlaLimit(maxBusinessServiceSla - slotPercentage * (maxBusinessServiceSla / 100));
        }
        if (criteria.isNull()) {
            enrichSearchCriteriaFromUser(requestInfo, criteria);
            return workflowRepository.getInboxCount(criteria);
        }
        return workflowRepository.getProcessInstancesCount(criteria);
    }

    private List<ProcessInstance> getUserBasedProcessInstances(RequestInfo requestInfo, ProcessInstanceSearchCriteria criteria) {
        enrichSearchCriteriaFromUser(requestInfo, criteria);
        return filterDuplicates(workflowRepository.getProcessInstancesForUserInbox(criteria));
    }

    public Integer getUserBasedProcessInstancesCount(RequestInfo requestInfo, ProcessInstanceSearchCriteria criteria) {
        return workflowRepository.getProcessInstancesForUserInboxCount(criteria);
    }

    private List<ProcessInstance> filterDuplicates(List<ProcessInstance> processInstances) {
        if (CollectionUtils.isEmpty(processInstances)) {
            return processInstances;
        }
        Map<String, ProcessInstance> map = new LinkedHashMap<>();
        for (ProcessInstance pi : processInstances) {
            map.put(pi.getBusinessId(), pi);
        }
        return new LinkedList<>(map.values());
    }

    public List statusCount(RequestInfo requestInfo, ProcessInstanceSearchCriteria criteria) {
        if (criteria.isNull() && !isNull(criteria.getBusinessService())
                && !criteria.getBusinessService().equalsIgnoreCase(WorkflowConstants.FSM_MODULE)) {
            enrichSearchCriteriaFromUser(requestInfo, criteria);
            return workflowRepository.getInboxStatusCount(criteria);
        }
        return workflowRepository.getProcessInstancesStatusCount(criteria);
    }

    private void enrichSearchCriteriaFromUser(RequestInfo requestInfo, ProcessInstanceSearchCriteria criteria) {
        util.enrichStatusesInSearchCriteria(requestInfo, criteria);
        criteria.setAssignee(requestInfo.getUserInfo().getUuid());
    }

    public List<ProcessInstance> escalatedApplicationsSearch(RequestInfo requestInfo, ProcessInstanceSearchCriteria criteria) {
        criteria.setIsEscalatedCount(false);
        List<String> businessIds = workflowRepository.fetchEscalatedApplicationsBusinessIdsFromDb(requestInfo, criteria);
        if (CollectionUtils.isEmpty(businessIds)) {
            return new ArrayList<>();
        }
        ProcessInstanceSearchCriteria sc = new ProcessInstanceSearchCriteria();
        sc.setBusinessIds(businessIds);
        sc.setTenantId(criteria.getTenantId());
        sc.setBusinessService(criteria.getBusinessService());
        return search(requestInfo, sc);
    }

    public Integer countEscalatedApplications(RequestInfo requestInfo, ProcessInstanceSearchCriteria criteria) {
        criteria.setIsEscalatedCount(true);
        return workflowRepository.getEscalatedApplicationsCount(requestInfo, criteria);
    }
}
