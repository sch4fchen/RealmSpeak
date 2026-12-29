package com.robin.magic_realm.components.quest.requirement;

import java.util.ArrayList;
import java.util.logging.Logger;
import java.util.regex.Pattern;

import javax.swing.JFrame;

import com.robin.game.objects.GameObject;
import com.robin.magic_realm.components.quest.CharacterActionType;
import com.robin.magic_realm.components.quest.Quest;
import com.robin.magic_realm.components.utility.Constants;
import com.robin.magic_realm.components.wrapper.CharacterWrapper;

public class QuestRequirementOpen extends QuestRequirement {
	private static Logger logger = Logger.getLogger(QuestRequirementOpen.class.getName());

	public static final String LOCATION_REGEX = "_regex";
	public static final String OPEN_BY_ANYONE = "_opnanyone";
	public static final String ADD_MARK = "_add_mark";
	public static final String REMOVE_MARK = "_remove_mark";
	
	public QuestRequirementOpen(GameObject go) {
		super(go);
	}

	@Override
	protected boolean testFulfillsRequirement(JFrame frame, CharacterWrapper character, QuestRequirementParams reqParams) {
		if (characterHasToOpenIt() && reqParams.actionType != CharacterActionType.Open && reqParams.actionType != CharacterActionType.ActivatingItem && reqParams.actionType != CharacterActionType.SearchTable) {
			return false;
		}

		String regex = getRegExFilter();		
		if (reqParams.actionType == CharacterActionType.Open || reqParams.actionType == CharacterActionType.ActivatingItem || reqParams.actionType == CharacterActionType.SearchTable) {
			if (regex != null && regex.trim().length() > 0) {
				Pattern pattern = Pattern.compile(regex);
				if (reqParams.actionType == CharacterActionType.Open || reqParams.actionType == CharacterActionType.SearchTable) {
					if (!pattern.matcher(reqParams.targetOfSearch.getName()).find()) {
						logger.fine(reqParams.targetOfSearch.getName()+" does not match regex /"+regex+"/");
					}
					else {
						updateMark(reqParams.targetOfSearch);
						return true;
					}
				}
				else if (reqParams.actionType == CharacterActionType.ActivatingItem) {
					GameObject item = reqParams.objectList.get(0);
					String itemName = item != null ? item.getName() : "Item";
						if (item == null || !pattern.matcher(itemName).find()) {
							logger.fine(itemName+" does not match regex /"+regex+"/");
						}
						else {
							updateMark(reqParams.targetOfSearch);
							return true;
						}
					}
				}
		}

		if (!characterHasToOpenIt()) {
			ArrayList<GameObject> needsToBeOpened = character.getGameData().getGameObjectsByNameRegex(getRegExFilter());
			for (GameObject location : needsToBeOpened) {
				if (!location.hasThisAttribute(Constants.NEEDS_OPEN) && !location.hasThisAttribute(Constants.SEARCH)) {
					updateMark(reqParams.targetOfSearch);
					return true;
				}
			}
		}
			
		return false;
	}

	private void updateMark(GameObject targetOfSearch) {
		String questId = getParentQuest().getGameObject().getStringId();
		if (addMark()) {
			Quest.GameObjectAddQuestMark(targetOfSearch, questId);
		}
		if (removeMark()) {
			Quest.GameObjectRemoveQuestMark(targetOfSearch, questId);
		}
	}
	
	@Override
	public RequirementType getRequirementType() {
		return RequirementType.Open;
	}
	@Override
	protected String buildDescription() {
		StringBuilder sb = new StringBuilder();
		sb.append(getRegExFilter()+" must be opened");
		if (characterHasToOpenIt()) {
			sb.append(" by the character");
		}
		sb.append(".");
		return sb.toString();
	}
	public String getRegExFilter() {
		return getString(LOCATION_REGEX);
	}
	private boolean characterHasToOpenIt() {
		return !getBoolean(OPEN_BY_ANYONE);
	}
	private boolean addMark() {
		return getBoolean(ADD_MARK);
	}
	private boolean removeMark() {
		return getBoolean(REMOVE_MARK);
	}
}