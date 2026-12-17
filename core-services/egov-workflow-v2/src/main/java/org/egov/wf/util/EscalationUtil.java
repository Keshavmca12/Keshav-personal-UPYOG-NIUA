package org.egov.wf.util;

import com.jayway.jsonpath.JsonPath;
import org.egov.tracer.model.CustomException;
import org.egov.wf.service.BusinessMasterService;
import org.egov.wf.web.models.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;
import org.springframework.util.CollectionUtils;

import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedList;
import java.util.List;
import java.util.Map;

import static org.egov.wf.util.WorkflowConstants.JSONPATH_AUTOESCALTION;
import static org.egov.wf.util.WorkflowConstants.JSONPATH_TEANANTIDS;
@SuppressWarnings({"java:S1488", "java:S2153", "java:S3740"})

@Component
public class EscalationUtil {


    private BusinessMasterService businessMasterService;


    @Autowired
    public EscalationUtil(BusinessMasterService businessMasterService) {
        this.businessMasterService = businessMasterService;
    }


    /**
     * Generates processInstance object for each businessId
     * @param tenantId
     * @param businessIds
     * @param escalation
     * @return
     */
    public List<ProcessInstance> getProcessInstances(String tenantId, List<String> businessIds, Escalation escalation){

        List<ProcessInstance> processInstances = new LinkedList<>();

        for(String businessId : businessIds){
            ProcessInstance processInstance = ProcessInstance.builder().businessId(businessId)
                                                .action(escalation.getAction())
                                                .businessService(escalation.getBusinessService())
                                                .moduleName(escalation.getModuleName())
                                                .tenantId(tenantId)
                                                .escalated(true)
                                                .build();
            processInstances.add(processInstance);
        }

        return processInstances;

    }


    /**
     * Return the state uuid based on the statusCode sent
     * @param statusCode
     * @param tenantId
     * @param businessService
     */
    public String getStatusUUID(String statusCode, String tenantId, String businessService){


        BusinessServiceSearchCriteria businessServiceSearchCriteria = new BusinessServiceSearchCriteria();
        businessServiceSearchCriteria.setTenantId(tenantId);
        businessServiceSearchCriteria.setBusinessServices(Collections.singletonList(businessService));

        List<BusinessService> businessServices = businessMasterService.search(businessServiceSearchCriteria);

        if(CollectionUtils.isEmpty(businessServices)){
            throw new CustomException("BUSINESSSERVICE_NOT_FOUND","No BusinessService found for tenantId: "+tenantId+" and code: "+businessService);
        }

        BusinessService resolvedService = businessServices.get(0);
        if (resolvedService == null) {
            throw new CustomException("STATUS_NOT_FOUND","No uuid found for tenantId: "+tenantId+" and status: "+statusCode);
        }

        String uuid = null;
        List<State> states = resolvedService.getStates();
        if (!CollectionUtils.isEmpty(states)) {
            for (State state : states) {
                if (state != null && state.getState() != null && state.getState().equalsIgnoreCase(statusCode)) {
                    uuid = state.getUuid();
                    break;
                }
            }
        }

        if(uuid == null){
            throw new CustomException("STATUS_NOT_FOUND","No uuid found for tenantId: "+tenantId+" and status: "+statusCode);
        }

        return uuid;

    }


    /**
     * Converts days to millisecond
     * @param day
     * @return
     */
    public Long daysToMillisecond(Double day){
        return daysToMillisecond((Object) day);
    }

    public Long daysToMillisecond(Object day){

        if(day == null)
            return null;

        if (!(day instanceof Number)) {
            return null;
        }

        return (long) (((Number) day).doubleValue() * 24L * 60 * 60 * 1000);
    }


    /**
     * Get Escalations for the given businessService from config
     * @param businessService
     * @return
     */
    public List<Escalation> getEscalationsFromConfig(String businessService, Object mdmsData){

        List<Map<String, Object>> configs = JsonPath.read(mdmsData,JSONPATH_AUTOESCALTION);
        HashMap<String, String> errorMap = new HashMap<>();
        List<Escalation> escalations = new LinkedList<>();

        for (Map<String, Object> map : configs) {
            String configBusinessService = (String) map.get("businessService");

            if(!configBusinessService.equalsIgnoreCase(businessService))
                continue;

            String state  = (String) map.get("state");
            String action  = (String) map.get("action");
            String module  = (String) map.get("module");
            String topic  = (String) map.get("topic");
            Long  stateSla = daysToMillisecond(map.get("stateSLA"));
            Long  businessSla = daysToMillisecond(map.get("businessSLA"));

            if(stateSla == null && businessSla == null)
                errorMap.put("INVALID_CONFIG","Both stateSLA and businessSLA are null for config with state: "+state+" and action: "+action);

            Escalation escalation = Escalation.builder().action(action).status(state)
                                    .businessService(businessService)
                                    .businessSlaExceededBy(businessSla)
                                    .stateSlaExceededBy(stateSla)
                                    .moduleName(module)
                                    .topic(topic)
                                    .build();

            escalations.add(escalation);
        }

        if(!errorMap.isEmpty())
            throw new CustomException(errorMap);

        return escalations;
    }


    /**
     * Get's the list of tenantIds from tenant master data
     * @param mdmsData
     * @return
     */
    public List<String> getTenantIds(Object mdmsData){

        return JsonPath.read(mdmsData, JSONPATH_TEANANTIDS);
    }


}
