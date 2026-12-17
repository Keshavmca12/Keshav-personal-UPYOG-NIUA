package org.egov.access.persistence.repository.rowmapper;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.egov.access.domain.model.Action;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Component;

@Component
public class ActionSearchRowMapper implements RowMapper<Action> {

	private static final String SERVICE_CODE = "servicecode";

	private final Map<String, List<Action>> actionMap = new HashMap<>();

	public Map<String, List<Action>> getActionMap() {
		return actionMap;
	}

	@Override
	public Action mapRow(final ResultSet rs, final int rowNum) throws SQLException {
		String serviceCode = rs.getString(SERVICE_CODE);
		if (!actionMap.containsKey(serviceCode)) {
			List<Action> actionList = new ArrayList<>();
			actionMap.put(serviceCode, prepareActionObject(rs, actionList));
		} else {
			prepareActionObject(rs, actionMap.get(serviceCode));
		}
		return null;
	}

	private List<Action> prepareActionObject(ResultSet rs, List<Action> actionList) throws SQLException {
		Action action = new Action();
		action.setId(rs.getLong("id"));
		action.setUrl(rs.getString("url"));
		action.setName(rs.getString("name"));
		action.setServiceCode(rs.getString(SERVICE_CODE));
		action.setDisplayName(rs.getString("displayname"));
		action.setEnabled(rs.getBoolean("enabled"));
		action.setParentModule(rs.getString("parentmodule"));
		action.setQueryParams(rs.getString("queryparams"));
		action.setOrderNumber(rs.getInt("ordernumber"));
		actionList.add(action);
		return actionList;
	}
}