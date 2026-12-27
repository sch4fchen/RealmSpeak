package com.robin.magic_realm.components.quest.requirement;

import java.util.ArrayList;
import java.util.regex.Pattern;

import javax.swing.JFrame;

import com.robin.game.objects.GameObject;
import com.robin.magic_realm.components.RealmComponent;
import com.robin.magic_realm.components.attribute.TileLocation;
import com.robin.magic_realm.components.quest.Quest;
import com.robin.magic_realm.components.wrapper.CharacterWrapper;

public class QuestRequirementMapChit extends QuestRequirement {
	public static final String CHIT = "_chit";
	public static final String SOUND = "_sound";
	public static final String WARNING = "_warning";
	public static final String REQ_MARK = "_req_mark";
	public static final String REQ_NO_MARK = "_req_no_mark";
	public static final String ADD_MARK = "_add_mark";
	public static final String REMOVE_MARK = "_remove_mark";

	public QuestRequirementMapChit(GameObject go) {
		super(go);
	}

	protected boolean testFulfillsRequirement(JFrame frame, CharacterWrapper character, QuestRequirementParams reqParams) {
		TileLocation loc = character.getCurrentLocation();
		ArrayList<GameObject> chitsToCheck = new ArrayList<>();
		if (loc == null || loc.tile == null) return false;
		for (GameObject go : loc.tile.getHold()) {
			RealmComponent rc = RealmComponent.getRealmComponent(go);
			if ((soundChits() && rc.isSound()) || (warningChits() && rc.isWarning())) {
				chitsToCheck.add(rc.getGameObject());
			}
		}
		
		boolean foundChit = false;
		String questId = getParentQuest().getGameObject().getStringId();
		Pattern pattern = getChitName().length()==0?null:Pattern.compile(getChitName());
		for (GameObject chit : chitsToCheck) {
			if (requiresMark() && !Quest.GameObjectHasQuestMark(chit, questId)) continue;;
			if (requiresNoMark() && Quest.GameObjectHasQuestMark(chit, questId)) continue;
			if (pattern==null || pattern.matcher(chit.getName()).find()) {
				updateChitMark(chit,questId);
				foundChit = true;
				continue;
			}
		}
		
		return foundChit;
	}
	
	private void updateChitMark(GameObject chit, String questId) {
		if (addMark()) {
			Quest.GameObjectAddQuestMark(chit, questId);
		}
		if (removeMark()) {
			Quest.GameObjectRemoveQuestMark(chit, questId);
		}
	}
	
	protected String buildDescription() {
		return "Character must be in the tile with the "+getChitName();
	}

	public String getChitName() {
		return getString(CHIT);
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
	public boolean soundChits() {
		return getBoolean(SOUND);
	}
	public boolean warningChits() {
		return getBoolean(WARNING);
	}

	public RequirementType getRequirementType() {
		return RequirementType.MapChit;
	}
}