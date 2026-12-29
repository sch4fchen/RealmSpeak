package com.robin.magic_realm.components.quest.requirement;

import java.util.logging.Logger;
import java.util.regex.Pattern;

import javax.swing.JFrame;

import com.robin.game.objects.GameObject;
import com.robin.magic_realm.components.RealmComponent;
import com.robin.magic_realm.components.quest.CharacterActionType;
import com.robin.magic_realm.components.quest.Quest;
import com.robin.magic_realm.components.quest.TradeType;
import com.robin.magic_realm.components.wrapper.CharacterWrapper;

public class QuestRequirementTrade extends QuestRequirement {
	private static Logger logger = Logger.getLogger(QuestRequirementTrade.class.getName());
	
	public static final String TRADE_TYPE = "_tt";
	public static final String TRADE_WITH_REGEX = "_trx";
	public static final String TRADE_ITEM_REGEX = "_irx";
	public static final String TRADE_ITEM = "_trade_item";
	public static final String TRADE_TREASURE = "_trade_treasure";
	public static final String TRADE_SPELL = "_trade_spell";
	public static final String TRADE_CONDITIONAL_FAME = "_trade_conditional_fame";
	public static final String REQ_MARK = "_req_mark";
	public static final String REQ_NO_MARK = "_req_no_mark";
	public static final String ADD_MARK = "_add_mark";
	public static final String REMOVE_MARK = "_remove_mark";

	public QuestRequirementTrade(GameObject go) {
		super(go);
	}

	protected boolean testFulfillsRequirement(JFrame frame, CharacterWrapper character, QuestRequirementParams reqParams) {
		if (reqParams.actionType!=CharacterActionType.Trading) {
			logger.fine("Character is not trading.");
			return false;
		}
		
		TradeType tt = getTradeType();
		if (!tt.toString().equals(reqParams.actionName)) {
			logger.fine("Character is not doing a "+tt.toString()+" trade.");
			return false;
		}
		
		String trader = getTradeWithRegEx();
		Pattern pattern = trader!=null && trader.trim().length()>0?Pattern.compile(trader):null;
		if (pattern==null || (reqParams.targetOfSearch!=null && pattern.matcher(reqParams.targetOfSearch.getName()).find())) {
			if (reqParams.objectList!=null && reqParams.objectList.size()>0) {
				String itemRegex = getTradeItemRegEx();
				Pattern itemPattern = itemRegex!=null && itemRegex.trim().length()>0?Pattern.compile(itemRegex):null;
				String questId = getParentQuest().getGameObject().getStringId();
				
				for (GameObject go:reqParams.objectList) {
					RealmComponent rc = RealmComponent.getRealmComponent(go);
					if ((!tradeItem() && !tradeTreasure() && !tradeSpell()) ||
							(tradeItem() && rc.isItem()) || (tradeTreasure() && rc.isTreasure()) || (tradeSpell() && rc.isSpell())) {							
						if (itemPattern==null || itemPattern.matcher(go.getName()).find()) {
							if (tradeWithConditionalFame()) {
								String nativeGroup = go.getThisAttribute(RealmComponent.NATIVE);
								GameObject traderGo = reqParams.targetOfSearch;
								String traderGroup = traderGo.getThisAttribute(RealmComponent.NATIVE);
								if (!nativeGroup.toLowerCase().matches(traderGroup.toLowerCase())) {
									continue;
								}
							}
							if (itemRequiresMark() && !Quest.GameObjectHasQuestMark(go, questId)) {
								continue;
							}
							if (itemRequiresNoMark() && Quest.GameObjectHasQuestMark(go, questId)) {
								continue;
							}
							
							if (markItem()) {
								Quest.GameObjectAddQuestMark(go, questId);
							}
							if (removeMarkFromItem()) {
								Quest.GameObjectRemoveQuestMark(go, questId);
							}
							return true;
						}
					}
				}
				if (itemRegex==null) {
					logger.fine("No objects of correct type were traded.");
				} else {
					logger.fine("No objects matching regex /"+itemRegex+"/ or of correct type were traded.");
				}
			}
			else {
				logger.fine("No objects were traded.");
			}
		}
		else {
			logger.fine("Trader doesn't match /"+trader+"/.");
		}
		
		return false;
	}
	
	protected String buildDescription() {
		TradeType tt = getTradeType();
		StringBuilder sb = new StringBuilder();
		sb.append("Must ");
		sb.append(tt.toString().toLowerCase());
		if (tradeItem()) {
			sb.append(" an item");
		}
		if (tradeTreasure()) {
			if (tradeItem()) {
				sb.append(" or");
			}
			sb.append(" a treasure");
		}
		if (tradeSpell()) {
			if (tradeTreasure() || (!tradeTreasure() && tradeItem())) {
				sb.append(" or");
			}
			sb.append(" a spell");
		}
		if (tradeWithConditionalFame()) {
			sb.append(" with conditional fame");
		}
		if (getTradeItemRegEx()!=null && !getTradeItemRegEx().isEmpty()) {
			if (tradeItem() || tradeTreasure() || tradeSpell()) {
				sb.append(",");	
			}
			sb.append(" the /");
			sb.append(getTradeItemRegEx());
			sb.append("/");
			if (tradeItem() || tradeTreasure() || tradeSpell()) {
				sb.append(",");	
			}
		}
		if (getTradeWithRegEx()!=null && !getTradeWithRegEx().isEmpty()) {
			sb.append(" ");	
			sb.append(tt==TradeType.Buy?"from":"to");
			sb.append(" the ");
			sb.append("/");
			sb.append(getTradeWithRegEx());
			sb.append("/");
		}
		sb.append(".");
		return sb.toString();
	}

	public RequirementType getRequirementType() {
		return RequirementType.Trade;
	}
	public TradeType getTradeType() {
		return TradeType.valueOf(getString(TRADE_TYPE));
	}
	public String getTradeWithRegEx() {
		return getString(TRADE_WITH_REGEX);
	}
	public String getTradeItemRegEx() {
		return getString(TRADE_ITEM_REGEX);
	}
	public boolean tradeItem() {
		return getBoolean(TRADE_ITEM);
	}
	public boolean tradeTreasure() {
		return getBoolean(TRADE_TREASURE);
	}
	public boolean tradeSpell() {
		return getBoolean(TRADE_SPELL);
	}
	public boolean tradeWithConditionalFame() {
		return getBoolean(TRADE_CONDITIONAL_FAME);
	}
	public boolean itemRequiresMark() {
		return getBoolean(REQ_MARK);
	}
	public boolean itemRequiresNoMark() {
		return getBoolean(REQ_NO_MARK);
	}
	public boolean markItem() {
		return getBoolean(ADD_MARK);
	}
	public boolean removeMarkFromItem() {
		return getBoolean(REMOVE_MARK);
	}
}