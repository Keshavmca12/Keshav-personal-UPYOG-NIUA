/*
 * eGov suite of products aim to improve the internal efficiency,transparency,
 * accountability and the service delivery of the government  organizations.
 *
 *  Copyright (C) 2016  eGovernments Foundation
 *
 *  The updated version of eGov suite of products as by eGovernments Foundation
 *  is available at http://www.egovernments.org
 *
 *  This program is free software: you can redistribute it and/or modify
 *  it under the terms of the GNU General Public License as published by
 *  the Free Software Foundation, either version 3 of the License, or
 *  any later version.
 *
 *  This program is distributed in the hope that it will be useful,
 *  but WITHOUT ANY WARRANTY; without even the implied warranty of
 *  MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 *  GNU General Public License for more details.
 *
 *  You should have received a copy of the GNU General Public License
 *  along with this program. If not, see http://www.gnu.org/licenses/ or
 *  http://www.gnu.org/licenses/gpl.html .
 *
 *  In addition to the terms of the GPL license to be adhered to in using this
 *  program, the following additional terms are to be complied with:
 *
 *      1) All versions of this program, verbatim or modified must carry this
 *         Legal Notice.
 *
 *      2) Any misrepresentation of the origin of the material is prohibited. It
 *         is required that all modified versions of this material be marked in
 *         reasonable ways as different from the original version.
 *
 *      3) This license does not grant any rights to any user of the program
 *         with regards to rights under trademark law for use of the trade names
 *         or trademarks of eGovernments Foundation.
 *
 *  In case of any queries, you can reach eGovernments Foundation at contact@egovernments.org.
 */

package org.egov.access.persistence.repository;

import com.jayway.jsonpath.JsonPath;
import org.egov.access.domain.model.Action;
import org.egov.access.persistence.repository.querybuilder.ActionQueryBuilder;
import org.egov.access.persistence.repository.rowmapper.ActionSearchRowMapper;
import org.egov.access.persistence.repository.rowmapper.ModuleSearchRowMapper;
import org.egov.access.web.contract.action.ActionRequest;
import org.egov.access.web.contract.action.ActionService;
import org.egov.access.web.contract.action.Module;
import org.egov.common.contract.request.RequestInfo;
import org.egov.mdms.model.MasterDetail;
import org.egov.mdms.model.MdmsCriteria;
import org.egov.mdms.model.MdmsCriteriaReq;
import org.egov.mdms.model.ModuleDetail;
import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.jdbc.support.rowset.SqlRowSet;
import org.springframework.stereotype.Repository;
import org.springframework.web.client.RestTemplate;

import java.io.UnsupportedEncodingException;
import java.sql.Timestamp;
import java.time.Instant;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Map.Entry;
import java.util.Set;

@Repository
public class ActionRepository {

	private static final Logger LOGGER = LoggerFactory.getLogger(ActionRepository.class);

	private static final String PARAM_QUERYPARAMS = "queryparams";
	private static final String PARAM_ENABLED = "enabled";
	private static final String PARAM_TENANTID = "tenantid";

	private final NamedParameterJdbcTemplate namedParameterJdbcTemplate;

	private final RestTemplate restTemplate;
	
	@Value("${role.mdms.filter}")
	private String roleFilter;
	@Value("${action.mdms.filter}")
	private String actionFilter;
	@Value("${action.mdms.search.filter}")
	private String actionSearchFilter;
	@Value("${egov.mdms.host}${egov.mdms.path}")
	private String url;
	@Value("${mdms.roleaction.path}")
	private String roleActionPath;
	@Value("${mdms.actions.path}")
	private String actionPath;
	
	@Value("${mdms.roleactionmodule.name}")
	private String roleActionModule;
	@Value("${mdms.actionstestmodule.name}")
	private String actionTestModule;
	@Value("${mdms.actionsmodule.name}")
	private String actionModule;
	@Value("${mdms.roleactionmaster.names}")
	private String roleActionMaster;
	@Value("${mdms.actionmaster.names}")
	private String actionMaster;
	@Value("${mdms.actionstest.path}")
	private String actionTestPath;

	public ActionRepository(NamedParameterJdbcTemplate namedParameterJdbcTemplate, RestTemplate restTemplate) {
		this.namedParameterJdbcTemplate = namedParameterJdbcTemplate;
		this.restTemplate = restTemplate;
	}

	private static Timestamp currentTimestamp() {
		return Timestamp.from(Instant.now());
	}

	public List<Action> createAction(final ActionRequest actionRequest) {

		LOGGER.info("Create Action Repository::{}", actionRequest);
		final String actionInsert = ActionQueryBuilder.insertActionQuery();

		List<Action> actions = actionRequest.getActions();

		List<Map<String, Object>> batchValues = new ArrayList<>(actions.size());
		for (Action action : actions) {
			batchValues.add(new MapSqlParameterSource("name", action.getName()).addValue("url", action.getUrl())
					.addValue("servicecode", action.getServiceCode()).addValue(PARAM_QUERYPARAMS, action.getQueryParams())
					.addValue("parentmodule", action.getParentModule()).addValue("ordernumber", action.getOrderNumber())
					.addValue("displayname", action.getDisplayName()).addValue(PARAM_ENABLED, action.isEnabled())
					.addValue("createdby", Long.valueOf(actionRequest.getRequestInfo().getUserInfo().getId()))
					.addValue("lastmodifiedby", Long.valueOf(actionRequest.getRequestInfo().getUserInfo().getId()))
					.addValue("createddate", currentTimestamp())
					.addValue("lastmodifieddate", currentTimestamp()).getValues());
		}

		namedParameterJdbcTemplate.batchUpdate(actionInsert, batchValues.toArray(new Map[actions.size()]));
		return actions;
	}

	public List<Action> updateAction(final ActionRequest actionRequest) {

		LOGGER.info("update Action Repository::{}", actionRequest);
		final String actionUpdate = ActionQueryBuilder.updateActionQuery();

		List<Action> actions = actionRequest.getActions();

		List<Map<String, Object>> batchValues = new ArrayList<>(actions.size());
		for (Action action : actions) {
			batchValues.add(new MapSqlParameterSource("url", action.getUrl())
					.addValue("servicecode", action.getServiceCode()).addValue(PARAM_QUERYPARAMS, action.getQueryParams())
					.addValue("parentmodule", action.getParentModule()).addValue("ordernumber", action.getOrderNumber())
					.addValue("displayname", action.getDisplayName()).addValue(PARAM_ENABLED, action.isEnabled())
					.addValue("lastmodifiedby", Long.valueOf(actionRequest.getRequestInfo().getUserInfo().getId()))
					.addValue("lastmodifieddate", currentTimestamp())
					.addValue("name", action.getName()).getValues());
		}

		namedParameterJdbcTemplate.batchUpdate(actionUpdate, batchValues.toArray(new Map[actions.size()]));
		return actions;
	}

	public boolean checkActionNameExit(String actionName) {

		String query = ActionQueryBuilder.checkActionNameExit();

		final Map<String, Object> parametersMap = new HashMap<>();

		parametersMap.put("name", actionName);
		SqlRowSet sqlRowSet = namedParameterJdbcTemplate.queryForRowSet(query, parametersMap);

		return sqlRowSet.next() && sqlRowSet.getLong("id") > 0;
	}

	public boolean checkCombinationOfUrlAndqueryparamsExist(String url, String queryParams) {

		String query = ActionQueryBuilder.checkCombinationOfUrlAndqueryparamsExist();

		final Map<String, Object> parametersMap = new HashMap<>();

		parametersMap.put("url", url);
		parametersMap.put(PARAM_QUERYPARAMS, queryParams);

		SqlRowSet sqlRowSet = namedParameterJdbcTemplate.queryForRowSet(query, parametersMap);

		return sqlRowSet.next() && sqlRowSet.getLong("id") > 0;

	}

	private Map<String, List<Action>> getActionsQueryBuilder(ActionRequest actionRequest) {

		ActionSearchRowMapper actionRowMapper = new ActionSearchRowMapper();

		final Map<String, Object> parametersMap = new HashMap<>();

		parametersMap.put("code", actionRequest.getRoleCodes());
		parametersMap.put(PARAM_TENANTID, actionRequest.getTenantId());

		String query = "select id,name,displayname,servicecode,url,queryparams,enabled,parentmodule,ordernumber from eg_action action where id IN(select actionid from eg_roleaction roleaction where roleaction.rolecode IN ( select code from eg_ms_role where code in (:code)) and roleaction.tenantid =:tenantid and action.id = roleaction.actionid )";

		if (actionRequest.getEnabled() != null) {
			query = query + " and enabled =:enabled ORDER BY id ASC";
			parametersMap.put(PARAM_ENABLED, actionRequest.getEnabled());
		} else {
			query = query + " ORDER BY id ASC";
		}

		LOGGER.info("Action Query : {}", query);
		namedParameterJdbcTemplate.query(query, parametersMap, actionRowMapper);
		return actionRowMapper.getActionMap();
	}

	private List<Module> getServiceQueryBuilder(ActionRequest actionRequest, Map<String, List<Action>> actionMap) {

		ModuleSearchRowMapper moduleRowMapper = new ModuleSearchRowMapper();

		Set<Entry<String, List<Action>>> set = actionMap.entrySet();

		Iterator<Entry<String, List<Action>>> iterator = set.iterator();

		List<String> codes = new ArrayList<>();

		while (iterator.hasNext()) {
			Entry<String, List<Action>> entry = iterator.next();
			codes.add(entry.getKey());
		}

		final Map<String, Object> parametersMap = new HashMap<>();

		parametersMap.put("codes", codes);
		parametersMap.put(PARAM_TENANTID, actionRequest.getTenantId());

		String query = "select id,name,code,parentmodule,displayname,enabled from service service where service.code in (:codes) and tenantid=:tenantid";

		if (actionRequest.getEnabled() != null) {
			query = query + " and enabled =:enabled ";
			parametersMap.put(PARAM_ENABLED, actionRequest.getEnabled());
		}

		LOGGER.info("services Query : {}", query);
		return namedParameterJdbcTemplate.query(query, parametersMap, moduleRowMapper);

	}

	private void appendRecursiveServiceQuery(StringBuilder allservicesQueryBuilder, ActionRequest actionRequest,
			boolean parentToChild) {
		String parentColumn = parentToChild ? "CAST(s1.parentmodule as bigint) = s2.id"
				: "CAST(s2.parentmodule as bigint) = s1.id";
		allservicesQueryBuilder.append("(WITH RECURSIVE nodes(id,code,name,parentmodule,displayname,enabled) AS ("
				+ " SELECT s1.id,s1.code, s1.name, s1.parentmodule,s1.displayname,s1.enabled"
				+ " FROM service s1 WHERE " + " id IN (:moduleCodes) UNION ALL"
				+ " SELECT s1.id,s1.code, s1.name, s1.parentmodule,s1.displayname,s1.enabled"
				+ " FROM nodes s2, service s1 WHERE ").append(parentColumn);
		if (actionRequest.getEnabled() != null) {
			allservicesQueryBuilder.append(" and s1.tenantid =:tenantid and s1.enabled =:enabled )");
		} else {
			allservicesQueryBuilder.append(" and s1.tenantid = :tenantid )");
		}
		allservicesQueryBuilder.append(" SELECT * FROM nodes )");
	}

	private List<Module> getAllServicesQueryBuilder(ActionRequest actionRequest, List<Module> moduleList) {

		StringBuilder allservicesQueryBuilder = new StringBuilder();

		ModuleSearchRowMapper moduleRowMapper = new ModuleSearchRowMapper();

		List<Long> moduleCodes = new ArrayList<>();
		for (Module module : moduleList) {
			moduleCodes.add(module.getId());
		}

		final Map<String, Object> parametersMap = new HashMap<>();

		parametersMap.put("moduleCodes", moduleCodes);
		parametersMap.put(PARAM_TENANTID, actionRequest.getTenantId());

		appendRecursiveServiceQuery(allservicesQueryBuilder, actionRequest, true);
		allservicesQueryBuilder.append(" UNION");
		appendRecursiveServiceQuery(allservicesQueryBuilder, actionRequest, false);

		if (actionRequest.getEnabled() != null) {
			parametersMap.put(PARAM_ENABLED, actionRequest.getEnabled());
		}

		if (LOGGER.isInfoEnabled()) {
			LOGGER.info("All Services Query : {}", allservicesQueryBuilder);
		}
		return namedParameterJdbcTemplate.query(allservicesQueryBuilder.toString(),
				parametersMap, moduleRowMapper);
	}

	public ActionService getAllActionsBasedOnRoles(ActionRequest actionRequest) {

		ActionService service = new ActionService();

		service.setModules(new ArrayList<>());

		List<Module> moduleList = null;

		List<Module> allServiceList = null;

		Map<String, List<Action>> actionMap = getActionsQueryBuilder(actionRequest);

		if (!actionMap.isEmpty()) {

			moduleList = getServiceQueryBuilder(actionRequest, actionMap);

		}

		if (moduleList != null && !moduleList.isEmpty()) {

			allServiceList = getAllServicesQueryBuilder(actionRequest, moduleList);

		}

		if (allServiceList != null && !allServiceList.isEmpty()) {

			List<Module> rootModules = prepareListOfRootModules(allServiceList, actionMap);

			for (Module module : rootModules) {

				getSubmodule(module, allServiceList, actionMap);

			}

			removeMainModuleDoesnotExistActions(rootModules);

			service.setModules(rootModules);
		}

		return service;
	}

	private List<Module> prepareListOfRootModules(List<Module> moduleList, Map<String, List<Action>> actionMap) {

		List<Module> mainModules = new ArrayList<>();

		for (Module module : moduleList) {

			if (module.getParentModule() == null || module.getParentModule().isEmpty()) {

				List<Module> subModule = new ArrayList<>();
				if (actionMap.containsKey(module.getCode())) {

					module.setActionList(actionMap.get(module.getCode()));
				}

				module.setSubModules(subModule);

				mainModules.add(module);

			}
		}

		return mainModules;
	}

	private void attachActionsIfPresent(Module module, Map<String, List<Action>> actionMap) {
		if (actionMap.containsKey(module.getCode())) {
			module.setActionList(actionMap.get(module.getCode()));
		}
	}

	private Module getSubmodule(Module module, List<Module> allModules, Map<String, List<Action>> actionMap) {

		if (!module.getSubModules().isEmpty()) {

			List<Module> subModuleList = new ArrayList<>();

			module.setSubModules(subModuleList);
		}

		for (Module childModule : allModules) {

			if (module.getId().toString().equals(childModule.getParentModule())) {

				attachActionsIfPresent(module, actionMap);

				module.getSubModules().add(childModule);

			}

		}

		if (!module.getSubModules().isEmpty()) {

			for (Module sub : module.getSubModules()) {

				List<Module> subModuleList = new ArrayList<>();

				sub.setSubModules(subModuleList);
				getSubmodule(sub, allModules, actionMap);
			}
		}

		return module;
	}

	private void removeMainModuleDoesnotExistActions(List<Module> modules) {

		modules.removeIf(module -> module.getSubModules() != null && module.getSubModules().isEmpty()
				&& module.getActionList() == null);

	}

	private String resolveActionPath(Action action, List<Module> allServiceList) {
		String path = "";
		if (allServiceList != null) {
			path = getPath(action.getServiceCode(), allServiceList);
		}

		if (!path.isEmpty()) {
			path = path + "." + action.getName();
			String[] output = path.split("\\.");

			for (Module mod : allServiceList) {

				if (mod.getName().equals(output[0]) && mod.getParentModule() != null) {

					path = "";
				}
			}

		}
		return path;
	}

	public List<Action> getAllActions(ActionRequest actionRequest) {

		List<Module> moduleList = null;

		List<Module> allServiceList = null;

		Map<String, List<Action>> actionMap = getActionsQueryBuilder(actionRequest);

		if (!actionMap.isEmpty()) {

			moduleList = getServiceQueryBuilder(actionRequest, actionMap);

		}

		if (moduleList != null && !moduleList.isEmpty()) {

			allServiceList = getAllServicesQueryBuilder(actionRequest, moduleList);

		}

		List<Action> actionList = new ArrayList<>();

		Set<Entry<String, List<Action>>> set = actionMap.entrySet();

		Iterator<Entry<String, List<Action>>> iterator = set.iterator();

		while (iterator.hasNext()) {

			Entry<String, List<Action>> entry = iterator.next();

			List<Action> actions = entry.getValue();

			for (Action action : actions) {

				action.setPath(resolveActionPath(action, allServiceList));

				actionList.add(action);
			}
		}

		return actionList;
	}
	

	public List<Action> getAllMDMSActions(ActionRequest actionRequest) throws JSONException, UnsupportedEncodingException {

		String res = "";
		Boolean enabled = true;
		String tenantid = "";
		String actFilter = actionFilter;
		String rFilter = roleFilter;
		String actSearchFilter = actionSearchFilter;
		List<String> rolecodes = actionRequest.getRoleCodes();
		String quotedRoleCodes = buildQuotedRoleCodeList(rolecodes);

		if (actionRequest.getTenantId() != null) {
			tenantid = actionRequest.getTenantId();
		}
		if (actionRequest.getEnabled() != null) {
			enabled = actionRequest.getEnabled();
		}

		rFilter = rFilter.replace("$rolecode", quotedRoleCodes);
		MdmsCriteriaReq mcq = getRoleActionMDMSCriteria(actionRequest, rFilter);

		try {
			res = restTemplate.postForObject(url, mcq, String.class);
		} catch (Exception e) {

			LOGGER.error("Exception while fetching actions from MDMS: {}", e.getMessage());
		}

		Object jsonObject = JsonPath.read(res, roleActionPath);
		JSONArray mdmsArray = new JSONArray(jsonObject.toString());
		String actionIdList = buildCommaSeparatedActionIds(mdmsArray);
		actFilter = actFilter.replace("$actionid", actionIdList);
		actSearchFilter = actSearchFilter.replace("$actionid", actionIdList);
		actFilter = actFilter.replace("$enabled", enabled.toString());

		MdmsCriteriaReq actionmcq = new MdmsCriteriaReq();
		List<MasterDetail> actionmasterDetails = new ArrayList<>();
		List<ModuleDetail> actionmoduleDetail = new ArrayList<>();
		actionmcq.setRequestInfo(getRInfo());
		MdmsCriteria actionmc = new MdmsCriteria();
		applyTenantIdToMdmsCriteria(tenantid, actionmc);
		if (actionRequest.getEnabled() != null) {
			getMdmsActionCriteria(actionRequest, actFilter, actionmcq, actionmasterDetails, actionmoduleDetail,
					actionmc);
		} else {
			getMdmsActionCriteria(actionRequest, actSearchFilter, actionmcq, actionmasterDetails, actionmoduleDetail,
					actionmc);
		}

		String actionres = restTemplate.postForObject(url, actionmcq, String.class);
		String jsonpath = actionRequest.getActionMaster() != null
				? actionTestPath + actionRequest.getActionMaster()
				: actionPath;

		Object action = JsonPath.read(actionres, jsonpath);

		JSONArray actionsArray = new JSONArray(action.toString());
		return convertToAction(actionRequest, actionsArray);
	}

	private static String buildQuotedRoleCodeList(List<String> rolecodes) {
		StringBuilder rolecodelist = new StringBuilder();
		for (int i = 0; i < rolecodes.size(); i++) {
			rolecodelist.append('\'');
			rolecodelist.append(rolecodes.get(i));
			rolecodelist.append('\'');
			if (i != rolecodes.size() - 1) {
				rolecodelist.append(',');
			}
		}
		return rolecodelist.toString();
	}

	private static String buildCommaSeparatedActionIds(JSONArray mdmsArray) throws JSONException {
		StringBuilder actionids = new StringBuilder();
		for (int i = 0; i < mdmsArray.length(); i++) {
			actionids.append(mdmsArray.getJSONObject(i).getInt("actionid"));
			if (i != mdmsArray.length() - 1) {
				actionids.append(',');
			}
		}
		return actionids.toString();
	}

	private static void applyTenantIdToMdmsCriteria(String tenantid, MdmsCriteria actionmc) {
		if (tenantid.contains(".")) {
			String[] stateid = tenantid.split("\\.");
			actionmc.setTenantId(stateid[0]);
		} else {
			actionmc.setTenantId(tenantid);
		}
	}

	private MdmsCriteriaReq getRoleActionMDMSCriteria(ActionRequest actionRequest, String roleFilter) {
		MdmsCriteriaReq mcq = new MdmsCriteriaReq();
		List<MasterDetail> masterDetails = new ArrayList<>();
		List<ModuleDetail> moduleDetail = new ArrayList<>();
		mcq.setRequestInfo(getRInfo());
		MdmsCriteria mc = new MdmsCriteria();
		mc.setTenantId(actionRequest.getTenantId());
		ModuleDetail md = new ModuleDetail();
		md.setModuleName(roleActionModule);
		MasterDetail masterDetail = new MasterDetail();
		masterDetail.setName(roleActionMaster);
		masterDetail.setFilter(roleFilter);
		masterDetails.add(masterDetail);
		md.setMasterDetails(masterDetails);
		moduleDetail.add(md);
		mc.setModuleDetails(moduleDetail);
		mcq.setMdmsCriteria(mc);
		return mcq;
	}

	private void getMdmsActionCriteria(ActionRequest actionRequest, String actionFilter, MdmsCriteriaReq actionmcq,
			List<MasterDetail> actionmasterDetails, List<ModuleDetail> actionmoduleDetail, MdmsCriteria actionmc) {
		ModuleDetail actionmd = new ModuleDetail();

		MasterDetail actionmasterDetail = new MasterDetail();
		if (actionRequest.getActionMaster() != null) {
			actionmd.setModuleName(actionTestModule);
			actionmasterDetail.setName(actionRequest.getActionMaster());
		} else {
			actionmd.setModuleName(actionModule);
			actionmasterDetail.setName(actionMaster);
		}

		actionmasterDetail.setFilter(actionFilter);
		actionmasterDetails.add(actionmasterDetail);
		actionmd.setMasterDetails(actionmasterDetails);
		actionmoduleDetail.add(actionmd);
		actionmc.setModuleDetails(actionmoduleDetail);
		actionmcq.setMdmsCriteria(actionmc);
	}

	private List<Action> convertToAction(ActionRequest actionRequest, JSONArray actionsArray)
			throws JSONException {
		List<Action> actionList = new ArrayList<>();
		for (int i = 0; i < actionsArray.length(); i++) {
			actionList.add(mapJsonObjectToAction(actionsArray.getJSONObject(i), actionRequest));
		}

		return actionList;
	}

	private Action mapJsonObjectToAction(JSONObject jsonObject, ActionRequest actionRequest) throws JSONException {
		Action act = new Action();
		act.setDisplayName(getStringOrEmpty(jsonObject, "displayName"));
		act.setUrl(getStringOrEmpty(jsonObject, "url"));
		act.setEnabled(readEnabledValue(jsonObject));
		act.setId(jsonObject.has("id") ? jsonObject.getLong("id") : 0L);
		act.setName(getStringOrEmpty(jsonObject, "name"));
		act.setOrderNumber(jsonObject.has("orderNumber") ? jsonObject.getInt("orderNumber") : 0);
		act.setParentModule(jsonObject.has("parentModule") ? jsonObject.get("parentModule").toString() : "");
		act.setPath(getStringOrEmpty(jsonObject, "path"));
		act.setQueryParams(jsonObject.has("queryParams") ? jsonObject.get("queryParams").toString() : "");
		act.setServiceCode(getStringOrEmpty(jsonObject, "serviceCode"));
		act.setNavigationURL(getStringOrEmpty(jsonObject, "navigationURL"));
		act.setLeftIcon(getStringOrEmpty(jsonObject, "leftIcon"));
		act.setRightIcon(getStringOrEmpty(jsonObject, "rightIcon"));
		act.setTenantId(actionRequest.getTenantId());
		return act;
	}

	private static String getStringOrEmpty(JSONObject jsonObject, String key) throws JSONException {
		return jsonObject.has(key) ? jsonObject.getString(key) : "";
	}

	private static boolean readEnabledValue(JSONObject jsonObject) throws JSONException {
		if (!jsonObject.has("enabled")) {
			return false;
		}
		Object enabledValue = jsonObject.get("enabled");
		if (enabledValue instanceof Boolean enabled) {
			return enabled;
		}
		if (enabledValue instanceof String enabledStr) {
			return Boolean.parseBoolean(enabledStr);
		}
		return false;
	}
    
	public static RequestInfo getRInfo() {
		RequestInfo ri = new RequestInfo();
		ri.setAction("action");
		ri.setAuthToken("a487e887-cafd-41cf-bb8a-2245acbb6c01");
		ri.setApiId("apiId");
		ri.setVer("version");
		ri.setDid("did");
		ri.setKey("key");
		ri.setMsgId("msgId");
		ri.setRequesterId("requestId");
		return ri;
	}
	
	private String getPath(String serviceCode, List<Module> modules) {

		for (Module module : modules) {

			if (serviceCode.equals(module.getCode())) {

				if (module.getParentModule() == null || module.getParentModule().isEmpty()) {

					return module.getName();

				}
				if (module.getParentModule() != null && !module.getParentModule().isEmpty()) {

					return getCompletePath(module, module.getName(), modules);

				}

			}
		}

		return "";
	}

	private String getCompletePath(Module module, String path, List<Module> modules) {

		if (modules.isEmpty()) {
			return path;
		}

		for (Module loopmodule : modules) {

			if (isRootParentMatch(module, loopmodule)) {

				return loopmodule.getName() + "." + path;

			}
			if (isNestedParentMatch(module, loopmodule)) {

				StringBuilder pathBuilder = new StringBuilder(loopmodule.getName()).append('.').append(path);

				String path2 = getCompletePath(loopmodule, "", modules);

				if (!path2.isEmpty()) {
					pathBuilder.insert(0, path2);
				}
				return pathBuilder.toString();
			}

		}
		return path;
	}

	private static boolean isRootParentMatch(Module module, Module loopmodule) {
		return (loopmodule.getParentModule() == null || loopmodule.getParentModule().isEmpty())
				&& module.getParentModule() != null
				&& module.getParentModule().equals(loopmodule.getId().toString());
	}

	private static boolean isNestedParentMatch(Module module, Module loopmodule) {
		return loopmodule.getParentModule() != null && !loopmodule.getParentModule().isEmpty()
				&& module.getParentModule().equals(loopmodule.getId().toString());
	}

}