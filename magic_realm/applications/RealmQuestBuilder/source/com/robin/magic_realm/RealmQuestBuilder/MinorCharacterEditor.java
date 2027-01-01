package com.robin.magic_realm.RealmQuestBuilder;

import java.awt.BorderLayout;
import java.awt.GridLayout;
import java.awt.event.*;
import java.io.File;
import java.util.ArrayList;

import javax.swing.*;
import javax.swing.event.*;
import javax.swing.filechooser.FileFilter;
import javax.swing.table.AbstractTableModel;

import com.robin.game.objects.GameData;
import com.robin.game.objects.GameObject;
import com.robin.game.objects.GameObjectBlockManager;
import com.robin.general.io.FileManager;
import com.robin.general.swing.*;
import com.robin.magic_realm.RealmQuestBuilder.AbilityEditor.AbilityType;
import com.robin.magic_realm.components.CharacterActionChitComponent;
import com.robin.magic_realm.components.RealmComponent;
import com.robin.magic_realm.components.quest.Quest;
import com.robin.magic_realm.components.quest.QuestConstants;
import com.robin.magic_realm.components.quest.QuestMinorCharacter;
import com.robin.magic_realm.components.utility.Constants;
import com.robin.magic_realm.components.wrapper.CharacterWrapper;

public class MinorCharacterEditor extends GenericEditor {
	
	private JFrame parent;
	private Quest quest;
	private QuestMinorCharacter minorCharacter;

	private JTextField name;
	private JCheckBox virtual;
	private JTextArea description;
	private JTable abilityTable;
	private QuestTableEditorPanel abilityEditor;
	private JLabel iconLabel;
	private JButton loadIconButton;
	private JButton clearIconButton;
	private JCheckBox hideLabelButton;
	private JTextField iconSizeInput;
	
	private ArrayList<String> abilityBlockNames;
	
	private FileManager graphicsManager;
	
	private String[] ACCEPT_EXT = {".png",".gif",".jpg"};
	private FileFilter loadFileFilter = new FileFilter() {
		public boolean accept(File f) {
			if (f.isDirectory()) {
				return true;
			}
			else if (f.isFile()) {
				for (int i=0;i<ACCEPT_EXT.length;i++) {
					if (f.getPath().toLowerCase().endsWith(ACCEPT_EXT[i])) {
						return true;
					}
				}
			}
			return false;
		}

		public String getDescription() {
			return "Graphics Files (*.png,*.gif,*.jpg)";
		}
	};
	
	public MinorCharacterEditor(JFrame parent, GameData realmSpeakData,Quest quest,QuestMinorCharacter minorCharacter) {
		super(parent, realmSpeakData);
		this.parent = parent;
		this.quest = quest;
		this.minorCharacter = minorCharacter;
		graphicsManager = new FileManager(parent,"JPG Files (*.jpg)","jpg");
		graphicsManager.setLoadFileFilter(loadFileFilter);
		initComponents();
		setLocationRelativeTo(parent);
		readMinorCharacter();
	}
	
	private void initComponents() {
		setTitle("Minor Character");
		setSize(640,480);
		setLayout(new BorderLayout());
		add(buildForm(),BorderLayout.CENTER);
		add(buildOkCancelLine(),BorderLayout.SOUTH);
		updateControls();
	}
	
	private void updateControls() {
		String locName = name.getText();
		boolean conflict = false;
		for (QuestMinorCharacter mc:quest.getMinorCharacters()) {
			if (mc!=minorCharacter && mc.getName().equals(locName)) {
				conflict = true;
				break;
			}
		}
		okButton.setEnabled(!conflict);
		
		boolean selected = abilityTable.getSelectedRowCount()>0;
		abilityEditor.getDeleteAction().setEnabled(selected);
		abilityEditor.getEditAction().setEnabled(selected);
	}

	protected boolean isValidForm() {
		return true;
	}
	
	protected void save() {
		saveMinorCharacter();
	}
	
	private void saveMinorCharacter() {
		minorCharacter.setName(name.getText());
		minorCharacter.setVirtual(virtual.isSelected());
		minorCharacter.setDescription(description.getText());
	}

	private void readMinorCharacter() {
		name.setText(minorCharacter.getName());
		virtual.setSelected(minorCharacter.isVirtual());
		description.setText(minorCharacter.getDescription());
		abilityBlockNames = minorCharacter.getAllAbilityBlockNames();
		iconSizeInput.setText(minorCharacter.getGameObject().getThisAttribute(Constants.ICON_SIZE));
		refreshIcon();
	}
	
	private Box buildForm() {
		Box form = Box.createVerticalBox();
		Box line;
		UniformLabelGroup group = new UniformLabelGroup();
		form.add(Box.createVerticalStrut(10));
		
		line = group.createLabelLine("Name");
		name = new JTextField();
		name.addCaretListener(new CaretListener() {
			public void caretUpdate(CaretEvent e) {
				updateControls();
			}
		});
		ComponentTools.lockComponentSize(name,200,25);
		line.add(name);
		virtual = new JCheckBox("Virtual - Does not to appear in inventory (e.g. ability)");
		virtual.setToolTipText("If a minor character is virtual, it won't appear in the character inventory.");
		line.add(Box.createHorizontalStrut(10));
		line.add(virtual);
		line.add(Box.createHorizontalGlue());
		form.add(line);
		form.add(Box.createVerticalStrut(10));
				
		line = group.createLabelLine("Description");
		description = new JTextArea(15,40);
		description.setLineWrap(true);
		description.setWrapStyleWord(true);
		line.add(new JScrollPane(description),BorderLayout.WEST);
		
		line.add(Box.createHorizontalStrut(20));
		
		JPanel chitDisplay = new JPanel(new BorderLayout());
		ComponentTools.lockComponentSize(chitDisplay,90,170);
		iconLabel = new JLabel();
		ComponentTools.lockComponentSize(iconLabel,90,80);
		iconLabel.setBorder(BorderFactory.createEtchedBorder());
		chitDisplay.add(iconLabel,BorderLayout.NORTH);
		JPanel buttons = new JPanel(new GridLayout(4,1));
		loadIconButton = new JButton("Load Icon");
		loadIconButton.addActionListener(new ActionListener() {
			public void actionPerformed(ActionEvent ev) {
				loadIcon();
				refreshIcon();
			}
		});
		buttons.add(loadIconButton,BorderLayout.SOUTH);
		clearIconButton = new JButton("Clear Icon");
		clearIconButton.addActionListener(new ActionListener() {
			public void actionPerformed(ActionEvent ev) {
				minorCharacter.getGameObject().setThisAttribute(Constants.ICON_FOLDER, QuestConstants.DEFAULT_MINOR_CHARACTER_ICON_FOLDER);
				minorCharacter.getGameObject().setThisAttribute(QuestConstants.DEFAULT_MINOR_CHARACTER_ICON_TYPE);
				refreshIcon();
			}
		});
		buttons.add(clearIconButton,BorderLayout.SOUTH);
		hideLabelButton = new JCheckBox("Hide Label");
		hideLabelButton.addItemListener(new ItemListener() {
			public void itemStateChanged(ItemEvent ev) {
				if (hideLabelButton.isSelected()) {
					minorCharacter.getGameObject().setThisAttribute(Constants.ICON_HIDE_LABEL);
				} else {
					minorCharacter.getGameObject().removeThisAttribute(Constants.ICON_HIDE_LABEL);
				}
				refreshIcon();
			}
		});
		buttons.add(hideLabelButton,BorderLayout.SOUTH);
		
		UniformLabelGroup iconSizeGroup = new UniformLabelGroup();
		Box iconSizeLabel = iconSizeGroup.createLabelLine("Icon Size");
		ComponentTools.lockComponentSize(name,90,25);
		iconSizeInput = new JTextField();
		iconSizeInput.addCaretListener(new CaretListener() {
			public void caretUpdate(CaretEvent e) {
				if (iconSizeInput.getText()!=null && !iconSizeInput.getText().isEmpty()) {
					minorCharacter.getGameObject().setThisAttribute(Constants.ICON_SIZE,iconSizeInput.getText());
				} else {
					minorCharacter.getGameObject().removeThisAttribute(Constants.ICON_SIZE);
				}
				refreshIcon();
			}
		});
		iconSizeLabel.add(iconSizeInput);
		buttons.add(iconSizeLabel,BorderLayout.SOUTH);
		chitDisplay.add(buttons,BorderLayout.SOUTH);
		
		line.add(chitDisplay,BorderLayout.EAST);
		line.add(Box.createHorizontalGlue());
		form.add(line);
		form.add(Box.createVerticalStrut(10));
		
		line = group.createLabelLine("Abilities");
		abilityTable = new JTable(new AbilityTableModel());
		abilityTable.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
		abilityTable.addMouseListener(new MouseAdapter() {
			public void mouseClicked(MouseEvent ev) {
				if (ev.getClickCount()==2) {
					abilityEditor.getEditAction().actionPerformed(new ActionEvent(abilityTable,0,"edit"));
				}
			}
		});
		abilityTable.getSelectionModel().addListSelectionListener(new ListSelectionListener() {
			public void valueChanged(ListSelectionEvent e) {
				updateControls();
			}
		});
		abilityEditor = new QuestTableEditorPanel("Abilities",abilityTable){
			public void add() {
				ButtonOptionDialog dialog = new ButtonOptionDialog(parent, null, "Choose an ability type:", "New Ability", true);
				for (AbilityType rt : AbilityType.values()) {
					if (rt == AbilityType.MonsterInteraction) continue; // new naming: MonsterImmunity, but this is needed for old abilities
					dialog.addSelectionObject(rt);
				}
				dialog.setLocationRelativeTo(this);
				dialog.setVisible(true);

				AbilityType selectedType = (AbilityType)dialog.getSelectedObject();
				if (selectedType != null) {
					String abilityBlock = getNextAbilityBlock();
					AbilityEditor editor = new AbilityEditor(parent,"New Ability",selectedType,new CharacterWrapper(GameObject.createEmptyGameObject()));
					editor.setLocationRelativeTo(this);
					editor.setVisible(true);
					if (!editor.getCanceledEdit()) {
						editor.update(minorCharacter.getGameObject(),abilityBlock);
						abilityBlockNames.add(abilityBlock);
					}
					abilityTable.clearSelection();
					abilityTable.revalidate();
					updateControls();
				}			}
			public void delete() {
				int row = abilityTable.getSelectedRow();
				String abilityBlock = abilityBlockNames.get(row);
				abilityBlockNames.remove(row);
				minorCharacter.getGameObject().removeAttributeBlock(abilityBlock);
				abilityTable.clearSelection();
				abilityTable.revalidate();
				updateControls();
			}
			public void edit() {
				int row = abilityTable.getSelectedRow();
				String abilityBlock = abilityBlockNames.get(row);
				AbilityType type = AbilityType.valueOf(minorCharacter.getGameObject().getAttribute(abilityBlock,QuestMinorCharacter.ABILITY_TYPE));
				CharacterWrapper template = new CharacterWrapper(GameObject.createEmptyGameObject());
				template.getGameObject().copyAttributeBlockFrom(minorCharacter.getGameObject(),abilityBlock);
				template.getGameObject().copyAttributeBlock(abilityBlock,AbilityEditor.TEMPLATE_ABILITY_BLOCK);
				if (type == AbilityType.ExtraChit) {
					GameObjectBlockManager manMinorChar = new GameObjectBlockManager(minorCharacter.getGameObject());
					GameObject go = manMinorChar.extractGameObjectFromBlocks(Constants.BONUS_CHIT+AbilityEditor.TEMPLATE_ABILITY_BLOCK,true);
					if (go != null) {
						CharacterActionChitComponent extraChit = new CharacterActionChitComponent(go);
						GameObjectBlockManager manTemplate = new GameObjectBlockManager(template.getGameObject());
						manTemplate.storeGameObjectInBlocks(extraChit.getGameObject(),Constants.BONUS_CHIT+AbilityEditor.TEMPLATE_ABILITY_BLOCK);
					}
				}
				AbilityEditor editor = new AbilityEditor(parent,"Edit Ability",type,template);
				editor.setLocationRelativeTo(this);
				editor.setVisible(true);
				if (!editor.getCanceledEdit()) {
					editor.update(minorCharacter.getGameObject(),abilityBlock);
					abilityTable.revalidate();
				}
			}
		};
		line.add(abilityEditor);
		form.add(line);
		form.add(Box.createVerticalGlue());
		
		return form;
	}
	private String getNextAbilityBlock() {
		int n=0;
		while(true) {
			String blockName = QuestMinorCharacter.ABILITY_BLOCK_NAME+n;
			if (!minorCharacter.getGameObject().hasAttributeBlock(blockName)) {
				return blockName;
			}
			n++;
		}
	}
	
	private class AbilityTableModel extends AbstractTableModel {
		public int getColumnCount() {
			return 1;
		}
		public String getColumnName(int colIndex) {
			return "Description";
		}
		public int getRowCount() {
			return abilityBlockNames==null?0:abilityBlockNames.size();
		}
		public Object getValueAt(int rowIndex, int columnIndex) {
			if (rowIndex<getRowCount()) {
				String blockName = abilityBlockNames.get(rowIndex);
				return minorCharacter.getGameObject().getAttribute(blockName,QuestMinorCharacter.ABILITY_DESCRIPTION);
			}
			return null;
		}
	}
		
	private void loadIcon() {
		File file = graphicsManager.getLoadPath();
		if (file!=null) {
			ImageIcon icon = IconFactory.findIcon(file.getAbsolutePath());
			if (icon!=null) {
				updateIcon(icon);
				repaint();
			}
		}
	}
		
	private void updateIcon(ImageIcon icon) {
		String iconFolder = QuestConstants.CUSTOM_ASSETS_PATH;
		String iconName = quest.getName().replace(" ","_")+QuestConstants.CUSTOM_ICON_PATH_MINOR_CHARACTERS+name.getText().replace(" ", "_");
		String iconPath = iconFolder+"/"+iconName;
		ImageCache._placeImage(iconPath,icon);
		minorCharacter.getGameObject().setThisAttribute(Constants.ICON_FOLDER,iconFolder);
		minorCharacter.getGameObject().setThisAttribute(Constants.ICON_TYPE,iconName);
	}
	
	private ImageIcon refreshIcon() {
		RealmComponent rc = RealmComponent.getRealmComponent(minorCharacter.getGameObject());
		ImageIcon imageIcon = new ImageIcon(rc.getImage());
		iconLabel.setIcon(imageIcon);
		return imageIcon;
	}
}