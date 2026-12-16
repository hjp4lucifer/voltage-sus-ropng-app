package cn.lucifer.voltagesusropngapp.ui;

import android.app.Activity;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.CompoundButton;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ListView;
import android.widget.TextView;
import android.widget.Toast;
import cn.lucifer.voltage.sus.card.CardUpgradeCandidate;
import cn.lucifer.voltage.sus.dict.CardRareEnum;
import cn.lucifer.voltage.sus.dict.CardTypeEnum;
import cn.lucifer.voltage.sus.dict.CharaConst;
import cn.lucifer.voltagesusropngapp.R;
import cn.lucifer.voltagesusropngapp.adt.CardUpgradeCandidateAdapter;
import cn.lucifer.voltagesusropngapp.service.CardUpgradeFilterAction;
import cn.lucifer.voltagesusropngapp.service.SimpleApiService;
import cn.lucifer.voltagesusropngapp.util.AppSettings;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * 卡牌升阶筛选页（FunctionFragment 的第三态）。
 * <p>
 * 一个页面内完成：条件区（可折叠）→ 查询（由 {@link SimpleApiService} 后台执行）→ 结果清单
 * （默认勾选非溢出候选，溢出浪费大于 0 的 SR 候选默认不勾选，仍可手动勾选 / 全选）
 * → 按清单顺序回填 card_id。条件区作为 ListView 的 header，查询成功后折叠为一行摘要，
 * 结果滑动时会随 header 一起滚出屏幕；确定按钮固定在底栏。
 * <p>
 * <b>结果接收器按视图生命周期注册/注销</b>（不是 onResume/onPause）：
 * 查询期间切后台再回来时仍能收到结果，避免页面永久停在"查询中"。
 */
public class CardUpgradeFilterPage {

	private static final int DEFAULT_CHARACTER_COUNT = 7;

	private static final int CHARACTERS_PER_ROW = 3;

	private final Activity activity;

	private final Context context;

	private final Callback callback;

	// ==================== 页面骨架 ====================

	private final ImageView btnPageBack;

	private final ListView listView;

	private final View layoutBottom;

	private final TextView textSelected;

	private final Button btnConfirm;

	// ==================== header ====================

	private final TextView textApplied;

	private final View layoutForm;

	private final TextView textSectionCharacter;

	private final LinearLayout layoutCharaDefault;

	private final TextView textExpand;

	private final LinearLayout layoutCharaOther;

	private final TextView textSectionType;

	private final LinearLayout layoutTypes;

	private final TextView textSectionRare;

	private final LinearLayout layoutRares;

	private final Button btnQuery;

	private final View layoutLoading;

	private final View layoutResultSummary;

	private final TextView textResultSummary;

	private final TextView textEmpty;

	private final Button btnSelectAll;

	private final Button btnSelectNone;

	private final CardUpgradeCandidateAdapter adapter;

	// ==================== 状态 ====================

	private final Set<Integer> selectedCharaIds = new HashSet<>();

	private final Set<Integer> selectedTypes = new HashSet<>();

	private final Set<Integer> selectedRares = new HashSet<>();

	/**
	 * 已勾选的 card_id（LinkedHashSet 仅用于稳定遍历；回填顺序以候选列表为准）
	 */
	private final Set<Integer> selectedCardIds = new LinkedHashSet<>();

	private final Map<Integer, CheckBox> charaCheckBoxes = new LinkedHashMap<>();

	private final Map<Integer, CheckBox> typeCheckBoxes = new LinkedHashMap<>();

	private final Map<Integer, CheckBox> rareCheckBoxes = new LinkedHashMap<>();

	private final List<CardUpgradeCandidate> candidates = new ArrayList<>();

	/**
	 * 发起查询时的条件快照（折叠摘要展示的是"实际生效"的条件）
	 */
	private final List<Integer> appliedCharaIds = new ArrayList<>();

	private final List<Integer> appliedTypes = new ArrayList<>();

	private final List<Integer> appliedRares = new ArrayList<>();

	private int otherCharacterCount;

	private boolean expandedOtherCharacters;

	private boolean loading;

	private boolean registered;

	private long requestId;

	/**
	 * 页面回调：关闭页面 / 回填 card_id
	 */
	public interface Callback {

		void onClose();

		void onApply(List<Integer> cardIds);
	}

	/**
	 * 结果广播接收器：查询结果回到主线程后渲染；请求标识不匹配的结果一律忽略
	 */
	private final BroadcastReceiver resultReceiver = new BroadcastReceiver() {
		@Override
		public void onReceive(Context receiveContext, Intent intent) {
			if (null == intent || !MainUIControl.SIMPLE_API_RESULT_ACTION.equals(intent.getAction())) {
				return;
			}
			long resultRequestId = intent.getLongExtra(MainUIControl.EXTRA_SIMPLE_API_REQUEST_ID, -1L);
			if (!loading || resultRequestId != requestId) {
				return;
			}

			boolean success = intent.getBooleanExtra(MainUIControl.EXTRA_SIMPLE_API_SUCCESS, false);
			finishLoading();
			if (!success) {
				Toast.makeText(context, R.string.filter_failed, Toast.LENGTH_SHORT).show();
				return;
			}

			Bundle data = intent.getBundleExtra(MainUIControl.EXTRA_SIMPLE_API_DATA);
			Object raw = null == data ? null : data.getSerializable(CardUpgradeFilterAction.RESULT_CANDIDATES);
			if (!(raw instanceof List)) {
				Toast.makeText(context, R.string.filter_failed, Toast.LENGTH_SHORT).show();
				return;
			}
			@SuppressWarnings("unchecked")
			List<CardUpgradeCandidate> result = (List<CardUpgradeCandidate>) raw;
			showResult(result);
		}
	};

	public CardUpgradeFilterPage(Activity activity, View rootView, Callback callback) {
		this.activity = activity;
		this.context = activity;
		this.callback = callback;

		btnPageBack = rootView.findViewById(R.id.btn_filter_back);
		listView = rootView.findViewById(R.id.listView_filter_candidates);
		layoutBottom = rootView.findViewById(R.id.layout_filter_bottom);
		textSelected = rootView.findViewById(R.id.text_filter_selected);
		btnConfirm = rootView.findViewById(R.id.btn_filter_confirm);

		View header = LayoutInflater.from(activity)
				.inflate(R.layout.layout_card_upgrade_filter_header, listView, false);

		textApplied = header.findViewById(R.id.text_filter_applied);
		layoutForm = header.findViewById(R.id.layout_filter_form);
		textSectionCharacter = header.findViewById(R.id.text_filter_section_character);
		layoutCharaDefault = header.findViewById(R.id.layout_filter_chara_default);
		textExpand = header.findViewById(R.id.text_filter_expand);
		layoutCharaOther = header.findViewById(R.id.layout_filter_chara_other);
		textSectionType = header.findViewById(R.id.text_filter_section_type);
		layoutTypes = header.findViewById(R.id.layout_filter_types);
		textSectionRare = header.findViewById(R.id.text_filter_section_rare);
		layoutRares = header.findViewById(R.id.layout_filter_rares);
		btnQuery = header.findViewById(R.id.btn_filter_query);
		layoutLoading = header.findViewById(R.id.layout_filter_loading);
		layoutResultSummary = header.findViewById(R.id.layout_result_summary);
		textResultSummary = header.findViewById(R.id.text_result_summary);
		textEmpty = header.findViewById(R.id.text_result_empty);
		btnSelectAll = header.findViewById(R.id.btn_filter_select_all);
		btnSelectNone = header.findViewById(R.id.btn_filter_select_none);

		listView.addHeaderView(header, null, false);
		adapter = new CardUpgradeCandidateAdapter(context, selectedCardIds);
		listView.setAdapter(adapter);

		bindListeners();
		buildCheckBoxes();
		registerResultReceiver();
		reset();
	}

	// ==================== 生命周期 ====================

	/**
	 * 每次进入筛选页时调用：恢复默认条件并清空上次结果
	 */
	public void onShow() {
		reset();
	}

	/**
	 * 视图销毁时调用：注销结果接收器
	 */
	public void release() {
		if (!registered) {
			return;
		}
		registered = false;
		try {
			activity.unregisterReceiver(resultReceiver);
		} catch (IllegalArgumentException e) {
			// 已注销，忽略
		}
	}

	/**
	 * 返回键 / 返回箭头：查询中拦截（防误触），否则关闭页面
	 *
	 * @return 恒为 true（事件已被消费）
	 */
	public boolean handleBack() {
		if (loading) {
			return true;
		}
		callback.onClose();
		return true;
	}

	// ==================== 初始化 ====================

	private void registerResultReceiver() {
		IntentFilter filter = new IntentFilter(MainUIControl.SIMPLE_API_RESULT_ACTION);
		activity.registerReceiver(resultReceiver, filter);
		registered = true;
	}

	private void bindListeners() {
		btnPageBack.setOnClickListener(new View.OnClickListener() {
			@Override
			public void onClick(View v) {
				handleBack();
			}
		});

		textApplied.setOnClickListener(new View.OnClickListener() {
			@Override
			public void onClick(View v) {
				expandForm();
			}
		});

		textExpand.setOnClickListener(new View.OnClickListener() {
			@Override
			public void onClick(View v) {
				expandedOtherCharacters = !expandedOtherCharacters;
				layoutCharaOther.setVisibility(expandedOtherCharacters ? View.VISIBLE : View.GONE);
				if (expandedOtherCharacters) {
					textExpand.setText(R.string.filter_collapse_other);
				} else {
					textExpand.setText(getString(R.string.filter_expand_other, otherCharacterCount));
				}
				listView.requestLayout();
			}
		});

		btnQuery.setOnClickListener(new View.OnClickListener() {
			@Override
			public void onClick(View v) {
				startQuery();
			}
		});

		btnSelectAll.setOnClickListener(new View.OnClickListener() {
			@Override
			public void onClick(View v) {
				if (loading) {
					return;
				}
				selectedCardIds.clear();
				for (CardUpgradeCandidate candidate : candidates) {
					selectedCardIds.add(candidate.cardId);
				}
				adapter.notifyDataSetChanged();
				updateSelectedCount();
			}
		});

		btnSelectNone.setOnClickListener(new View.OnClickListener() {
			@Override
			public void onClick(View v) {
				if (loading) {
					return;
				}
				selectedCardIds.clear();
				adapter.notifyDataSetChanged();
				updateSelectedCount();
			}
		});

		btnConfirm.setOnClickListener(new View.OnClickListener() {
			@Override
			public void onClick(View v) {
				applySelection();
			}
		});

		listView.setOnItemClickListener(new android.widget.AdapterView.OnItemClickListener() {
			@Override
			public void onItemClick(android.widget.AdapterView<?> parent, View view, int position, long id) {
				if (loading) {
					return;
				}
				Object item = parent.getItemAtPosition(position);
				if (!(item instanceof CardUpgradeCandidate)) {
					return;
				}
				CardUpgradeCandidate candidate = (CardUpgradeCandidate) item;
				if (selectedCardIds.contains(candidate.cardId)) {
					selectedCardIds.remove(candidate.cardId);
				} else {
					selectedCardIds.add(candidate.cardId);
				}
				adapter.notifyDataSetChanged();
				updateSelectedCount();
			}
		});
	}

	/**
	 * 构建三组勾选项：人物默认 7 人 + 折叠其余；类型全选；稀有度仅 R / SR，默认 R
	 */
	private void buildCheckBoxes() {
		List<Integer> charaIds = new ArrayList<>(CharaConst.charaNames().keySet());
		int defaultCount = Math.min(DEFAULT_CHARACTER_COUNT, charaIds.size());
		addCharacterRows(layoutCharaDefault, charaIds.subList(0, defaultCount));
		otherCharacterCount = charaIds.size() - defaultCount;
		if (otherCharacterCount > 0) {
			addCharacterRows(layoutCharaOther, charaIds.subList(defaultCount, charaIds.size()));
			textExpand.setVisibility(View.VISIBLE);
			textExpand.setText(getString(R.string.filter_expand_other, otherCharacterCount));
		}

		for (CardTypeEnum type : CardTypeEnum.values()) {
			final int typeValue = type.getType();
			CheckBox checkBox = newCheckBox(type.getName());
			checkBox.setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener() {
				@Override
				public void onCheckedChanged(CompoundButton buttonView, boolean isChecked) {
					if (isChecked) {
						selectedTypes.add(typeValue);
					} else {
						selectedTypes.remove(typeValue);
					}
					updateSectionTitles();
				}
			});
			typeCheckBoxes.put(typeValue, checkBox);
			layoutTypes.addView(checkBox, rowWeightParams());
		}

		CardRareEnum[] rareValues = new CardRareEnum[]{CardRareEnum.r, CardRareEnum.sr};
		for (CardRareEnum rare : rareValues) {
			final int rareValue = rare.getRare();
			CheckBox checkBox = newCheckBox(rare.getRareName());
			checkBox.setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener() {
				@Override
				public void onCheckedChanged(CompoundButton buttonView, boolean isChecked) {
					if (isChecked) {
						selectedRares.add(rareValue);
					} else {
						selectedRares.remove(rareValue);
					}
					updateSectionTitles();
				}
			});
			rareCheckBoxes.put(rareValue, checkBox);
			layoutRares.addView(checkBox, rowWeightParams());
		}
	}

	/**
	 * 每行 3 个 CheckBox，按 {@code ids} 顺序填充
	 */
	private void addCharacterRows(LinearLayout container, List<Integer> ids) {
		LinearLayout row = null;
		for (int index = 0; index < ids.size(); index++) {
			if (0 == index % CHARACTERS_PER_ROW) {
				row = new LinearLayout(context);
				row.setOrientation(LinearLayout.HORIZONTAL);
				container.addView(row, new LinearLayout.LayoutParams(
						LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT));
			}
			final int charaId = ids.get(index);
			String name = CharaConst.nameOf(charaId);
			CheckBox checkBox = newCheckBox(null == name ? String.valueOf(charaId) : name);
			checkBox.setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener() {
				@Override
				public void onCheckedChanged(CompoundButton buttonView, boolean isChecked) {
					if (isChecked) {
						selectedCharaIds.add(charaId);
					} else {
						selectedCharaIds.remove(charaId);
					}
					updateSectionTitles();
				}
			});
			charaCheckBoxes.put(charaId, checkBox);
			if (null != row) {
				row.addView(checkBox, rowWeightParams());
			}
		}
	}

	private CheckBox newCheckBox(String text) {
		CheckBox checkBox = new CheckBox(context);
		checkBox.setText(text);
		checkBox.setTextSize(13);
		checkBox.setMaxLines(1);
		checkBox.setEllipsize(TextUtils.TruncateAt.END);
		return checkBox;
	}

	private LinearLayout.LayoutParams rowWeightParams() {
		return new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
	}

	// ==================== 查询 ====================

	private void startQuery() {
		if (loading) {
			return;
		}
		if (!validateSelection()) {
			Toast.makeText(context, R.string.filter_select_one_per_group, Toast.LENGTH_SHORT).show();
			return;
		}
		if (null != AppSettings.getRunningServiceChecked(context)) {
			Toast.makeText(context, R.string.filter_service_busy, Toast.LENGTH_SHORT).show();
			return;
		}

		snapshotAppliedSelection();
		loading = true;
		requestId = System.currentTimeMillis();

		btnQuery.setEnabled(false);
		btnQuery.setText(R.string.filter_querying);
		layoutLoading.setVisibility(View.VISIBLE);
		btnPageBack.setEnabled(false);
		btnConfirm.setEnabled(false);
		btnSelectAll.setEnabled(false);
		btnSelectNone.setEnabled(false);
		setFormEnabled(false);

		Intent intent = new Intent(context, SimpleApiService.class);
		intent.putExtra(SimpleApiService.SIMPLE_API_TAG, SimpleApiService.SIMPLE_API_START);
		intent.putExtra(SimpleApiService.EXTRA_ACTION, CardUpgradeFilterAction.ACTION);
		intent.putExtra(SimpleApiService.EXTRA_REQUEST_ID, requestId);
		intent.putExtra(CardUpgradeFilterAction.EXTRA_CHARA_IDS, toIntArray(appliedCharaIds));
		intent.putExtra(CardUpgradeFilterAction.EXTRA_TYPES, toIntArray(appliedTypes));
		intent.putExtra(CardUpgradeFilterAction.EXTRA_RARES, toIntArray(appliedRares));

		try {
			context.startService(intent);
		} catch (Exception e) {
			// 启动失败（如后台限制）时不能停在加载态
			finishLoading();
			Toast.makeText(context, R.string.filter_failed, Toast.LENGTH_SHORT).show();
		}
	}

	private void snapshotAppliedSelection() {
		appliedCharaIds.clear();
		appliedCharaIds.addAll(selectedCharaIds);
		appliedTypes.clear();
		appliedTypes.addAll(selectedTypes);
		appliedRares.clear();
		appliedRares.addAll(selectedRares);
	}

	private boolean validateSelection() {
		return !selectedCharaIds.isEmpty() && !selectedTypes.isEmpty() && !selectedRares.isEmpty();
	}

	private void finishLoading() {
		loading = false;
		btnQuery.setEnabled(true);
		btnQuery.setText(R.string.filter_btn_query);
		layoutLoading.setVisibility(View.GONE);
		btnPageBack.setEnabled(true);
		btnSelectAll.setEnabled(true);
		btnSelectNone.setEnabled(true);
		setFormEnabled(true);
		updateSelectedCount();
	}

	private void setFormEnabled(boolean enabled) {
		for (CheckBox checkBox : charaCheckBoxes.values()) {
			checkBox.setEnabled(enabled);
		}
		for (CheckBox checkBox : typeCheckBoxes.values()) {
			checkBox.setEnabled(enabled);
		}
		for (CheckBox checkBox : rareCheckBoxes.values()) {
			checkBox.setEnabled(enabled);
		}
		textExpand.setEnabled(enabled);
	}

	// ==================== 结果 ====================

	private void showResult(List<CardUpgradeCandidate> result) {
		candidates.clear();
		candidates.addAll(result);
		selectedCardIds.clear();
		for (CardUpgradeCandidate candidate : result) {
			if (0 == candidate.targetOverflowWaste) {
				selectedCardIds.add(candidate.cardId);
			}
		}
		adapter.setCandidates(candidates);

		textApplied.setText(getString(R.string.filter_applied, buildAppliedSummary()));
		textApplied.setVisibility(View.VISIBLE);
		layoutForm.setVisibility(View.GONE);
		layoutResultSummary.setVisibility(View.VISIBLE);
		layoutBottom.setVisibility(View.VISIBLE);

		boolean empty = result.isEmpty();
		textEmpty.setVisibility(empty ? View.VISIBLE : View.GONE);
		textResultSummary.setVisibility(empty ? View.GONE : View.VISIBLE);
		btnSelectAll.setVisibility(empty ? View.GONE : View.VISIBLE);
		btnSelectNone.setVisibility(empty ? View.GONE : View.VISIBLE);

		updateSelectedCount();
		listView.requestLayout();
		listView.setSelection(0);
	}

	private void expandForm() {
		textApplied.setVisibility(View.GONE);
		layoutForm.setVisibility(View.VISIBLE);
		listView.requestLayout();
	}

	private void applySelection() {
		if (loading || selectedCardIds.isEmpty()) {
			return;
		}
		List<Integer> cardIds = new ArrayList<>();
		for (CardUpgradeCandidate candidate : candidates) {
			if (selectedCardIds.contains(candidate.cardId)) {
				cardIds.add(candidate.cardId);
			}
		}
		callback.onApply(cardIds);
	}

	private void updateSelectedCount() {
		int total = candidates.size();
		int selected = selectedCardIds.size();
		int r = 0;
		int sr = 0;
		for (CardUpgradeCandidate candidate : candidates) {
			if (CardRareEnum.r.getRare() == candidate.rare) {
				r++;
			} else if (CardRareEnum.sr.getRare() == candidate.rare) {
				sr++;
			}
		}
		textResultSummary.setText(getString(R.string.filter_summary, total, selected, r, sr));
		textSelected.setText(getString(R.string.filter_selected, selected, total));
		btnConfirm.setEnabled(selected > 0);
	}

	// ==================== 重置与文案 ====================

	private void reset() {
		loading = false;
		requestId = 0L;
		candidates.clear();
		selectedCardIds.clear();

		selectedCharaIds.clear();
		for (int charaId = 1; charaId <= DEFAULT_CHARACTER_COUNT; charaId++) {
			if (charaCheckBoxes.containsKey(charaId)) {
				selectedCharaIds.add(charaId);
			}
		}
		selectedTypes.clear();
		for (CardTypeEnum type : CardTypeEnum.values()) {
			selectedTypes.add(type.getType());
		}
		selectedRares.clear();
		selectedRares.add(CardRareEnum.r.getRare());

		for (Map.Entry<Integer, CheckBox> entry : charaCheckBoxes.entrySet()) {
			entry.getValue().setChecked(selectedCharaIds.contains(entry.getKey()));
		}
		for (Map.Entry<Integer, CheckBox> entry : typeCheckBoxes.entrySet()) {
			entry.getValue().setChecked(selectedTypes.contains(entry.getKey()));
		}
		for (Map.Entry<Integer, CheckBox> entry : rareCheckBoxes.entrySet()) {
			entry.getValue().setChecked(selectedRares.contains(entry.getKey()));
		}

		appliedCharaIds.clear();
		appliedTypes.clear();
		appliedRares.clear();

		expandedOtherCharacters = false;
		layoutCharaOther.setVisibility(View.GONE);
		textExpand.setVisibility(otherCharacterCount > 0 ? View.VISIBLE : View.GONE);
		textExpand.setText(getString(R.string.filter_expand_other, otherCharacterCount));

		layoutForm.setVisibility(View.VISIBLE);
		textApplied.setVisibility(View.GONE);
		layoutResultSummary.setVisibility(View.GONE);
		layoutBottom.setVisibility(View.GONE);
		layoutLoading.setVisibility(View.GONE);
		textEmpty.setVisibility(View.GONE);
		textResultSummary.setVisibility(View.VISIBLE);
		btnSelectAll.setVisibility(View.VISIBLE);
		btnSelectNone.setVisibility(View.VISIBLE);
		btnQuery.setEnabled(true);
		btnQuery.setText(R.string.filter_btn_query);
		btnPageBack.setEnabled(true);
		btnConfirm.setEnabled(false);
		setFormEnabled(true);
		updateSectionTitles();
		adapter.setCandidates(candidates);
		listView.requestLayout();
		listView.setSelection(0);
	}

	private void updateSectionTitles() {
		textSectionCharacter.setText(getString(R.string.filter_section_character, selectedCharaIds.size()));
		textSectionType.setText(getString(R.string.filter_section_type, selectedTypes.size(),
				CardTypeEnum.values().length));
		textSectionRare.setText(getString(R.string.filter_section_rare, selectedRares.size()));
	}

	private String buildAppliedSummary() {
		List<String> parts = new ArrayList<>();
		parts.add(getString(R.string.filter_summary_characters, appliedCharaIds.size()));
		parts.add(buildTypeSummary());
		parts.add(buildRareSummary());
		return join(parts, " · ");
	}

	private String buildTypeSummary() {
		if (appliedTypes.size() == CardTypeEnum.values().length) {
			return getString(R.string.filter_summary_all_types);
		}
		List<String> names = new ArrayList<>();
		for (CardTypeEnum type : CardTypeEnum.values()) {
			if (appliedTypes.contains(type.getType())) {
				names.add(type.getName());
			}
		}
		return join(names, "/");
	}

	private String buildRareSummary() {
		List<String> names = new ArrayList<>();
		CardRareEnum[] rareValues = new CardRareEnum[]{CardRareEnum.r, CardRareEnum.sr};
		for (CardRareEnum rare : rareValues) {
			if (appliedRares.contains(rare.getRare())) {
				names.add(rare.getRareName());
			}
		}
		return join(names, "/");
	}

	private String getString(int resId, Object... args) {
		return context.getString(resId, args);
	}

	private static String join(List<String> values, String separator) {
		StringBuilder builder = new StringBuilder();
		for (int index = 0; index < values.size(); index++) {
			if (index > 0) {
				builder.append(separator);
			}
			builder.append(values.get(index));
		}
		return builder.toString();
	}

	private static int[] toIntArray(Collection<Integer> values) {
		int[] result = new int[values.size()];
		int index = 0;
		for (Integer value : values) {
			result[index] = null == value ? 0 : value;
			index++;
		}
		return result;
	}
}
