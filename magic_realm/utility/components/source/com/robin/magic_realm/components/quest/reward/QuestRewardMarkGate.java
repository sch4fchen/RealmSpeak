package com.robin.magic_realm.components.quest.reward;

import java.util.ArrayList;
import java.util.regex.Pattern;

import javax.swing.JFrame;

import com.robin.game.objects.GameObject;
import com.robin.game.objects.GamePool;
import com.robin.general.util.RandomNumber;
import com.robin.magic_realm.components.ClearingDetail;
import com.robin.magic_realm.components.RealmComponent;
import com.robin.magic_realm.components.attribute.TileLocation;
import com.robin.magic_realm.components.quest.Quest;
import com.robin.magic_realm.components.swing.RealmComponentOptionChooser;
import com.robin.magic_realm.components.wrapper.CharacterWrapper;

public class QuestRewardMarkGate extends QuestReward {
	
	public static final String GATE_REGEX = "_regex";
	public static final String CHARACTERS_CLEARING = "_ch_cl";
	public static final String CHARACTERS_TILE = "_ch_tile";
	public static final String CHOOSE_GATE = "_choose_gate";
	public static final String RANDOM_GATE = "_rnd_gate";
	public static final String REMOVE = "_rmv_mrk";
	
	public QuestRewardMarkGate(GameObject go) {
		super(go);
	}

	public void processReward(JFrame frame, CharacterWrapper character) {
		ArrayList<GameObject> gates;
		if (charactersClearingOnly()) {
			TileLocation current = character.getCurrentLocation();
			if (!current.isInClearing()) return;
			gates = new ArrayList<>();
			for (RealmComponent rc : current.clearing.getClearingComponents()) {
				if (rc.isGate()) {
					gates.add(rc.getGameObject());
				}
			}
		} else if (charactersTileOnly()) {
			TileLocation current = character.getCurrentLocation();
			gates = new ArrayList<>();
			for (ClearingDetail cl : current.tile.getClearings()) {
				for (RealmComponent rc : cl.getClearingComponents()) {
					if (rc.isGate()) {
						gates.add(rc.getGameObject());
					}
				}
			}
		} else {
			GamePool pool = new GamePool(character.getGameData().getGameObjects());
			gates = pool.find(RealmComponent.GATE);
		}
		String regex = getGateRegEx().trim();
		Pattern pattern = regex.length()==0?null:Pattern.compile(regex);
		ArrayList<GameObject> allGates = new ArrayList<>();
		String questId = getParentQuest().getGameObject().getStringId();
		for (GameObject go:gates) {
			if (pattern==null || pattern.matcher(go.getName()).find()) {
				if (randomGate() || chooseGate()) {
					if (removeMark() && !Quest.GameObjectHasQuestMark(go,questId)) continue;
					if (!removeMark() && Quest.GameObjectHasQuestMark(go,questId)) continue;
					allGates.add(go);
				} else {
					if (removeMark()) {
						Quest.GameObjectRemoveQuestMark(go,questId);
					} else {
						Quest.GameObjectAddQuestMark(go,questId);
					}
				}
			}
		}
		if (allGates.size() == 0) return;
		if (chooseGate()) {
			RealmComponentOptionChooser chooser = new RealmComponentOptionChooser(frame,"Choose one gate to mark:",false);
			chooser.addGameObjects(allGates,false);
			chooser.setVisible(true);
			RealmComponent selectedGate = chooser.getFirstSelectedComponent();
			if (removeMark()) {
				Quest.GameObjectRemoveQuestMark(selectedGate.getGameObject(),questId);
			} else {
				Quest.GameObjectAddQuestMark(selectedGate.getGameObject(),questId);
			}
		}
		if (randomGate()) {
			if (removeMark()) {
				Quest.GameObjectRemoveQuestMark(allGates.get(RandomNumber.getRandom(allGates.size())),questId);
			} else {
				Quest.GameObjectAddQuestMark(allGates.get(RandomNumber.getRandom(allGates.size())),questId);
			}
		}
	}

	public String getDescription() {
		if (randomGate() || chooseGate()) {
			StringBuffer sb = new StringBuffer();
			if (randomGate()) {
				sb.append("Mark a random gate");
			} else {
				sb.append("Mark a gate");
			}
			if (charactersClearingOnly()) {
				sb.append(" in current clearing");
			}
			if (charactersTileOnly()) {
				sb.append(" in current tile");
			}
			sb.append(".");
			return sb.toString();
		}
		StringBuffer sb = new StringBuffer();
		sb.append("Mark all gates");
		if (charactersClearingOnly()) {
			sb.append(" in current clearing");
		}
		if (charactersTileOnly()) {
			sb.append(" in current tile");
		}
		sb.append(" matching the name: "+getGateRegEx());
		return sb.toString();
	}

	public RewardType getRewardType() {
		return RewardType.MarkGate;
	}
	
	public String getGateRegEx() {
		return getString(GATE_REGEX);
	}
	
	private Boolean charactersClearingOnly() {
		return getBoolean(CHARACTERS_CLEARING);
	}
	
	private Boolean charactersTileOnly() {
		return getBoolean(CHARACTERS_TILE);
	}
	
	private Boolean chooseGate() {
		return getBoolean(CHOOSE_GATE);
	}
	
	private Boolean randomGate() {
		return getBoolean(RANDOM_GATE);
	}
	
	private Boolean removeMark() {
		return getBoolean(REMOVE);
	}
}