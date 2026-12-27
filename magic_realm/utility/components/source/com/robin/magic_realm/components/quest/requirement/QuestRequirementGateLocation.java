package com.robin.magic_realm.components.quest.requirement;

import java.util.ArrayList;
import java.util.regex.Pattern;

import javax.swing.JFrame;

import com.robin.game.objects.GameObject;
import com.robin.magic_realm.components.ClearingDetail;
import com.robin.magic_realm.components.RealmComponent;
import com.robin.magic_realm.components.attribute.TileLocation;
import com.robin.magic_realm.components.quest.Quest;
import com.robin.magic_realm.components.wrapper.CharacterWrapper;

public class QuestRequirementGateLocation extends QuestRequirement {
	public static final String GATE = "_gate";
	public static final String TILE = "_tile";
	public static final String REQ_MARK = "_req_mark";
	public static final String REQ_NO_MARK = "_req_no_mark";
	public static final String ADD_MARK = "_add_mark";
	public static final String REMOVE_MARK = "_remove_mark";

	public QuestRequirementGateLocation(GameObject go) {
		super(go);
	}

	protected boolean testFulfillsRequirement(JFrame frame, CharacterWrapper character, QuestRequirementParams reqParams) {
		TileLocation loc = character.getCurrentLocation();
		ArrayList<GameObject> gatesToCheck = new ArrayList<>();
		if (currentTile()) {
			if (loc == null || loc.tile == null) return false;
			for (ClearingDetail cl : loc.tile.getClearings()) {
				for (RealmComponent rc : cl.getClearingComponents()) {
					if (rc.isGate()) {
						gatesToCheck.add(rc.getGameObject());
					}
				}
			}
		}
		else {
			if (loc == null || loc.clearing == null) return false;
			for (RealmComponent rc : loc.clearing.getClearingComponents()) {
				if (rc.isGate()) {
					gatesToCheck.add(rc.getGameObject());
				}
			}
		}
		
		boolean foundGate = false;
		String questId = getParentQuest().getGameObject().getStringId();
		Pattern pattern = getGateName().length()==0?null:Pattern.compile(getGateName());
		for (GameObject gate : gatesToCheck) {
			if (requiresMark() && !Quest.GameObjectHasQuestMark(gate, questId)) continue;;
			if (requiresNoMark() && Quest.GameObjectHasQuestMark(gate, questId)) continue;
			if (pattern==null || pattern.matcher(gate.getName()).find()) {
				updateGateMark(gate,questId);
				foundGate = true;
				continue;
			}
		}
		
		return foundGate;
	}
	
	private void updateGateMark(GameObject gate, String questId) {
		if (addMark()) {
			Quest.GameObjectAddQuestMark(gate, questId);
		}
		if (removeMark()) {
			Quest.GameObjectRemoveQuestMark(gate, questId);
		}
	}
	
	protected String buildDescription() {
		if (currentTile()) {
			return "Character must be in the tile with the "+getGateName();
		}
		return "Character must be in the clearing with the "+getGateName();
	}

	public String getGateName() {
		return getString(GATE);
	}
	
	public boolean currentTile() {
		return getBoolean(TILE);
	}
	public boolean requiresMark() {
		return getBoolean(REQ_MARK);
	}
	public boolean requiresNoMark() {
		return getBoolean(REQ_NO_MARK);
	}
	public boolean addMark() {
		return getBoolean(ADD_MARK);
	}
	public boolean removeMark() {
		return getBoolean(REMOVE_MARK);
	}

	public RequirementType getRequirementType() {
		return RequirementType.GateLocation;
	}
}