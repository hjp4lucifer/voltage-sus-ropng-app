package cn.lucifer.voltagesusropngapp.fragment;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.DialogInterface;
import android.content.Intent;
import android.content.IntentFilter;
import android.os.Bundle;
import android.support.v4.app.Fragment;
import android.support.v7.app.AlertDialog;
import android.util.Log;
import android.view.KeyEvent;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ListView;
import android.widget.TextView;
import android.widget.Toast;
import cn.lucifer.voltage.sus.auto.AutoRaidGacha;
import cn.lucifer.voltage.sus.dict.CharaConst;
import cn.lucifer.voltagesusropngapp.MainActivity;
import cn.lucifer.voltagesusropngapp.R;
import cn.lucifer.voltagesusropngapp.adt.CharaChoiceAdapter;
import cn.lucifer.voltagesusropngapp.adt.LogAdapter;
import cn.lucifer.voltagesusropngapp.service.AutoArenaService;
import cn.lucifer.voltagesusropngapp.service.AutoCardUpgradeService;
import cn.lucifer.voltagesusropngapp.service.AutoPresentBatchService;
import cn.lucifer.voltagesusropngapp.service.AutoPresentCharacterService;
import cn.lucifer.voltagesusropngapp.service.AutoRaidClimbService;
import cn.lucifer.voltagesusropngapp.service.AutoRaidGachaService;
import cn.lucifer.voltagesusropngapp.ui.CardUpgradeFilterPage;
import cn.lucifer.voltagesusropngapp.ui.MainUIControl;
import cn.lucifer.voltagesusropngapp.util.AppSettings;
import cn.lucifer.voltagesusropngapp.util.LogPrinter;
import java.util.ArrayList;
import java.util.List;

/**
 * 功能页：列表态展示所有功能，聚焦态展示单个功能的参数、运行控制和日志
 */
public class FunctionFragment extends Fragment {

	// ==================== 功能标识常量 ====================

	private static final String FUNC_ARENA_BATTLE = "arena_battle";
	private static final String FUNC_RAID_GACHA = "raid_gacha";
	private static final String FUNC_RAID_CLIMB = "raid_climb";
	private static final String FUNC_CARD_UPGRADE = "card_upgrade";
	private static final String FUNC_PRESENT_CHARACTER = "present_character";
	private static final String FUNC_PRESENT_BATCH = "present_batch";

	// ==================== 列表态视图 ====================

	private View layoutListState;
	private LinearLayout groupDaily;
	private LinearLayout groupEvent;
	private LinearLayout groupPresent;

	// ==================== 聚焦态视图 ====================

	private View layoutFocusState;
	private ImageView btnBack;
	private TextView textFocusTitle;
	private TextView textFocusStatus;
	private Button btnFocusStart;
	private LinearLayout layoutParams;

	// 聚焦态参数行
	private View paramArenaIdRow;
	private EditText editArenaId;
	private View paramRaidIdRow;
	private EditText editRaidId;
	private View paramSleepBaseRow;
	private EditText editSleepBase;
	private View paramCardUpgradeIdsRow;
	private EditText editCardUpgradeIds;
	private Button btnFilterCardUpgrade;
	private View paramCharacterNameRow;
	private EditText editCharacterName;
	private Button btnChooseCharacter;
	private View paramExcludeNameRow;
	private EditText editExcludeName;
	private View paramMaxCountRow;
	private EditText editMaxCount;

	// ==================== 卡牌升阶筛选页（第三态） ====================

	private View layoutFilterState;
	private CardUpgradeFilterPage filterPage;
	private boolean filterPageVisible;

	// ==================== 日志 ====================

	private ListView listViewLog;
	private LogAdapter logAdapter;

	// ==================== 状态 ====================

	/**
	 * 当前聚焦的功能标识，null 表示处于列表态
	 */
	private String currentFocusFunction;

	/**
	 * 当前运行的服务名称，null 表示空闲
	 */
	private String currentRunningService;

	/**
	 * 运行中的详情
	 */
	private String currentRunningDetail;

	// ==================== 广播接收器 ====================

	private BroadcastReceiver logReceiver = new BroadcastReceiver() {
		@Override
		public void onReceive(Context context, Intent intent) {
			String logText = intent.getExtras().getString(LogPrinter.EXTRA_LOG_NAME);
			addLog(logText);
		}
	};

	private BroadcastReceiver statusReceiver = new BroadcastReceiver() {
		@Override
		public void onReceive(Context context, Intent intent) {
			String status = intent.getStringExtra(MainUIControl.EXTRA_STATUS);
			String serviceName = intent.getStringExtra(MainUIControl.EXTRA_SERVICE_NAME);
			String detail = intent.getStringExtra(MainUIControl.EXTRA_DETAIL);

			if (MainUIControl.STATUS_RUNNING.equals(status)) {
				currentRunningService = serviceName;
				currentRunningDetail = detail;
				updateStates();
			} else if (MainUIControl.STATUS_STOPPED.equals(status)) {
				currentRunningService = null;
				currentRunningDetail = null;
				updateStates();
			}
		}
	};

	@Override
	public View onCreateView(LayoutInflater inflater, ViewGroup container, Bundle savedInstanceState) {
		View root = inflater.inflate(R.layout.fragment_function, container, false);

		// 列表态视图
		layoutListState = root.findViewById(R.id.layout_list_state);
		groupDaily = root.findViewById(R.id.group_daily);
		groupEvent = root.findViewById(R.id.group_event);
		groupPresent = root.findViewById(R.id.group_present);

		// 聚焦态视图
		layoutFocusState = root.findViewById(R.id.layout_focus_state);
		btnBack = root.findViewById(R.id.btn_back);
		textFocusTitle = root.findViewById(R.id.text_focus_title);
		textFocusStatus = root.findViewById(R.id.text_focus_status);
		btnFocusStart = root.findViewById(R.id.btn_focus_start);
		layoutParams = root.findViewById(R.id.layout_params);

		// 参数行
		paramArenaIdRow = root.findViewById(R.id.param_arena_id_row);
		editArenaId = root.findViewById(R.id.edit_arena_id);
		paramRaidIdRow = root.findViewById(R.id.param_raid_id_row);
		editRaidId = root.findViewById(R.id.edit_raid_id);
		paramSleepBaseRow = root.findViewById(R.id.param_sleep_base_row);
		editSleepBase = root.findViewById(R.id.edit_sleep_base);
		paramCardUpgradeIdsRow = root.findViewById(R.id.param_card_upgrade_ids_row);
		editCardUpgradeIds = root.findViewById(R.id.edit_card_upgrade_ids);
		btnFilterCardUpgrade = root.findViewById(R.id.btn_filter_card_upgrade);
		paramCharacterNameRow = root.findViewById(R.id.param_character_name_row);
		editCharacterName = root.findViewById(R.id.edit_character_name);
		btnChooseCharacter = root.findViewById(R.id.btn_choose_character);
		paramExcludeNameRow = root.findViewById(R.id.param_exclude_name_row);
		editExcludeName = root.findViewById(R.id.edit_exclude_name);
		paramMaxCountRow = root.findViewById(R.id.param_max_count_row);
		editMaxCount = root.findViewById(R.id.edit_max_count);

		// 卡牌升阶筛选页（第三态）
		layoutFilterState = root.findViewById(R.id.layout_filter_state);
		filterPage = new CardUpgradeFilterPage(getActivity(), layoutFilterState,
				new CardUpgradeFilterPage.Callback() {
					@Override
					public void onClose() {
						closeFilterPage();
					}

					@Override
					public void onApply(List<Integer> cardIds) {
						applyFilteredCardIds(cardIds);
					}
				});

		// 日志
		listViewLog = root.findViewById(R.id.listView_log);
		logAdapter = new LogAdapter(getContext());
		listViewLog.setAdapter(logAdapter);

		// 返回按钮
		btnBack.setOnClickListener(new View.OnClickListener() {
			@Override
			public void onClick(View v) {
				if (isCurrentFunctionRunning()) {
					return;
				}
				switchToListState();
			}
		});

		// 开始按钮
		btnFocusStart.setOnClickListener(new View.OnClickListener() {
			@Override
			public void onClick(View v) {
				startCurrentFunction();
			}
		});

		// 角色选择按钮
		btnChooseCharacter.setOnClickListener(new View.OnClickListener() {
			@Override
			public void onClick(View v) {
				showCharacterPicker();
			}
		});

		// 卡牌升阶筛选按钮
		btnFilterCardUpgrade.setOnClickListener(new View.OnClickListener() {
			@Override
			public void onClick(View v) {
				openFilterPage();
			}
		});

		// 返回键拦截
		root.setFocusableInTouchMode(true);
		root.requestFocus();
		root.setOnKeyListener(new View.OnKeyListener() {
			@Override
			public boolean onKey(View v, int keyCode, KeyEvent event) {
				if (keyCode == KeyEvent.KEYCODE_BACK && event.getAction() == KeyEvent.ACTION_UP) {
					if (filterPageVisible) {
						// 查询中由页面拦截（防误触），否则关闭筛选页
						filterPage.handleBack();
						return true;
					}
					if (currentFocusFunction != null) {
						if (isCurrentFunctionRunning()) {
							return true;
						}
						switchToListState();
						return true;
					}
				}
				return false;
			}
		});

		return root;
	}

	@Override
	public void onResume() {
		super.onResume();

		// 注册日志广播
		IntentFilter logFilter = new IntentFilter();
		logFilter.addAction(LogPrinter.LOG_RECEIVER_ACTION);
		getActivity().registerReceiver(logReceiver, logFilter);

		// 注册状态广播
		IntentFilter statusFilter = new IntentFilter();
		statusFilter.addAction(MainUIControl.STATUS_RECEIVER_ACTION);
		getActivity().registerReceiver(statusReceiver, statusFilter);

		// 恢复状态
		restoreRunningState();
	}

	@Override
	public void onPause() {
		super.onPause();
		try {
			getActivity().unregisterReceiver(logReceiver);
		} catch (Exception e) {
			Log.w("FunctionFragment", "unregisterReceiver logReceiver error", e);
		}
		try {
			getActivity().unregisterReceiver(statusReceiver);
		} catch (Exception e) {
			Log.w("FunctionFragment", "unregisterReceiver statusReceiver error", e);
		}
	}

	@Override
	public void onDestroyView() {
		if (null != filterPage) {
			filterPage.release();
			filterPage = null;
		}
		filterPageVisible = false;
		setBottomNavVisible(true);
		super.onDestroyView();
	}

	// ==================== 列表态 ====================

	/**
	 * 刷新列表态的功能行
	 */
	private void refreshFunctionList() {
		groupDaily.removeAllViews();
		groupEvent.removeAllViews();
		groupPresent.removeAllViews();

		// 日常功能
		addFunctionRow(groupDaily, FUNC_CARD_UPGRADE, R.string.action_card_upgrade);

		// Event 功能
		addFunctionRow(groupEvent, FUNC_ARENA_BATTLE, R.string.action_arena_battle);
		addFunctionRow(groupEvent, FUNC_RAID_GACHA, R.string.action_raid_gacha);
		addFunctionRow(groupEvent, FUNC_RAID_CLIMB, R.string.action_raid_climb);

		// 礼物功能
		addFunctionRow(groupPresent, FUNC_PRESENT_CHARACTER, R.string.action_present_character);
		addFunctionRow(groupPresent, FUNC_PRESENT_BATCH, R.string.action_present_batch);
	}

	/**
	 * 添加一个功能行到指定分组
	 */
	private void addFunctionRow(LinearLayout group, final String funcId, int titleResId) {
		View rowView = LayoutInflater.from(getContext()).inflate(R.layout.item_function, group, false);

		TextView textTitle = rowView.findViewById(R.id.text_function_title);
		final TextView textStatus = rowView.findViewById(R.id.text_function_status);
		ImageView btnEnter = rowView.findViewById(R.id.btn_function_enter);

		textTitle.setText(titleResId);

		// 设置状态
		String serviceName = funcIdToServiceName(funcId);
		if (serviceName != null && serviceName.equals(currentRunningService)) {
			textStatus.setText(R.string.status_running);
			rowView.setTag(R.id.tag_function_running, true);
		} else if (currentRunningService != null) {
			textStatus.setText(getString(R.string.hint_blocked_by_other, getServiceDisplayName(currentRunningService)));
			rowView.setEnabled(false);
			rowView.setTag(R.id.tag_function_running, false);
		} else {
			textStatus.setText(R.string.status_not_running);
			rowView.setTag(R.id.tag_function_running, false);
		}

		// 点击整行进入聚焦态
		rowView.setOnClickListener(new View.OnClickListener() {
			@Override
			public void onClick(View v) {
				if (currentRunningService != null && !funcIdToServiceName(funcId).equals(currentRunningService)) {
					// 被其他功能阻塞，不可进入
					return;
				}
				switchToFocusState(funcId);
			}
		});

		group.addView(rowView);
	}

	// ==================== 两态切换 ====================

	/**
	 * 切换到列表态
	 */
	private void switchToListState() {
		if (filterPageVisible) {
			closeFilterPage();
		}
		setBottomNavVisible(true);
		currentFocusFunction = null;
		layoutListState.setVisibility(View.VISIBLE);
		layoutFocusState.setVisibility(View.GONE);
		refreshFunctionList();
	}

	/**
	 * 切换到聚焦态
	 */
	private void switchToFocusState(String funcId) {
		currentFocusFunction = funcId;

		// 设置标题
		textFocusTitle.setText(getFunctionDisplayName(funcId));

		// 配置参数区
		configureParamsForFunction(funcId);

		// 更新运行状态
		updateFocusState();

		// 切换视图
		layoutListState.setVisibility(View.GONE);
		layoutFocusState.setVisibility(View.VISIBLE);
	}

	// ==================== 卡牌升阶筛选页 ====================

	/**
	 * 进入筛选页：模态显示（隐藏底部导航），并把条件重置为默认值
	 */
	private void openFilterPage() {
		if (filterPageVisible || null != currentRunningService) {
			return;
		}
		filterPageVisible = true;
		filterPage.onShow();
		layoutListState.setVisibility(View.GONE);
		layoutFocusState.setVisibility(View.GONE);
		layoutFilterState.setVisibility(View.VISIBLE);
		setBottomNavVisible(false);
	}

	/**
	 * 退出筛选页：丢弃条件与结果，恢复聚焦态与底部导航
	 */
	private void closeFilterPage() {
		if (!filterPageVisible) {
			return;
		}
		filterPageVisible = false;
		layoutFilterState.setVisibility(View.GONE);
		layoutFocusState.setVisibility(View.VISIBLE);
		setBottomNavVisible(true);
	}

	/**
	 * 回填：按结果清单顺序把 card_id 以逗号连接后覆盖输入框（仍由[开始]时落库）
	 */
	private void applyFilteredCardIds(List<Integer> cardIds) {
		StringBuilder builder = new StringBuilder();
		for (int index = 0; index < cardIds.size(); index++) {
			if (index > 0) {
				builder.append(',');
			}
			builder.append(cardIds.get(index));
		}
		editCardUpgradeIds.setText(builder.toString());
		closeFilterPage();
		Toast.makeText(getContext(), getString(R.string.filter_filled, cardIds.size()), Toast.LENGTH_SHORT).show();
	}

	/**
	 * 隐藏/恢复底部导航（筛选页是模态子页面）
	 */
	private void setBottomNavVisible(boolean visible) {
		if (null != getActivity() && getActivity() instanceof MainActivity) {
			((MainActivity) getActivity()).setBottomNavVisible(visible);
		}
	}

	// ==================== 参数配置 ====================

	/**
	 * 根据功能类型配置参数区的显示/隐藏及预填值
	 */
	private void configureParamsForFunction(String funcId) {
		// 先隐藏所有参数
		layoutParams.setVisibility(View.GONE);
		paramArenaIdRow.setVisibility(View.GONE);
		paramRaidIdRow.setVisibility(View.GONE);
		paramSleepBaseRow.setVisibility(View.GONE);
		paramCardUpgradeIdsRow.setVisibility(View.GONE);
		paramCharacterNameRow.setVisibility(View.GONE);
		paramExcludeNameRow.setVisibility(View.GONE);
		paramMaxCountRow.setVisibility(View.GONE);

		switch (funcId) {
			case FUNC_ARENA_BATTLE:
				layoutParams.setVisibility(View.VISIBLE);
				paramArenaIdRow.setVisibility(View.VISIBLE);
				editArenaId.setText(String.valueOf(AppSettings.getArenaId(getContext())));
				break;
			case FUNC_RAID_GACHA:
				layoutParams.setVisibility(View.VISIBLE);
				paramRaidIdRow.setVisibility(View.VISIBLE);
				paramSleepBaseRow.setVisibility(View.VISIBLE);
				String raidId = AppSettings.getRaidId(getContext());
				if (raidId != null) {
					editRaidId.setText(raidId);
				}
				// 轮间延时与设置页共享同一份 SharedPreferences 配置，按已保存值回填
				editSleepBase.setText(String.valueOf(AppSettings.getSleepBaseMs(getContext())));
				break;
			case FUNC_RAID_CLIMB:
				// Event 爬楼只复用 raidId（其余参数取全局配置），不显示轮间延时行
				layoutParams.setVisibility(View.VISIBLE);
				paramRaidIdRow.setVisibility(View.VISIBLE);
				String climbRaidId = AppSettings.getRaidId(getContext());
				if (climbRaidId != null) {
					editRaidId.setText(climbRaidId);
				}
				break;
			case FUNC_CARD_UPGRADE:
				layoutParams.setVisibility(View.VISIBLE);
				paramCardUpgradeIdsRow.setVisibility(View.VISIBLE);
				String cardIds = AppSettings.getCardUpgradeIdListRaw(getContext());
				if (cardIds != null) {
					editCardUpgradeIds.setText(cardIds);
				}
				break;
			case FUNC_PRESENT_CHARACTER:
				layoutParams.setVisibility(View.VISIBLE);
				paramCharacterNameRow.setVisibility(View.VISIBLE);
				String charName = AppSettings.getCharacterName(getContext());
				if (charName != null) {
					editCharacterName.setText(charName);
				}
				break;
			case FUNC_PRESENT_BATCH:
				layoutParams.setVisibility(View.VISIBLE);
				paramExcludeNameRow.setVisibility(View.VISIBLE);
				paramMaxCountRow.setVisibility(View.VISIBLE);
				String excludeName = AppSettings.getExcludeName(getContext());
				if (excludeName != null) {
					editExcludeName.setText(excludeName);
				}
				editMaxCount.setText(String.valueOf(AppSettings.getMaxCount(getContext())));
				break;
			default:
				// 无参数功能，不显示参数区
				break;
		}
	}

	// ==================== 角色选择器 ====================

	/**
	 * 弹出色选择列表（序号列 + 名字列），数据来自库层角色静态表 {@link CharaConst}
	 * <p>
	 * 点选后<b>只把角色名</b>回填输入框：输入框内容最终会被拿去与礼物名做 contains 匹配，
	 * 若把「序号 + 名字」的展示串写进去将永远匹配不到——展示与回填必须解耦
	 */
	private void showCharacterPicker() {
		final List<Integer> charaIdList = new ArrayList<>(CharaConst.charaNames().keySet());
		if (charaIdList.isEmpty()) {
			return;
		}

		CharaChoiceAdapter adapter = new CharaChoiceAdapter(getContext(), charaIdList);
		new AlertDialog.Builder(getContext())
				.setTitle(R.string.dialog_title_choose_character)
				.setAdapter(adapter, new DialogInterface.OnClickListener() {
					@Override
					public void onClick(DialogInterface dialog, int which) {
						String characterName = CharaConst.nameOf(charaIdList.get(which));
						if (characterName != null) {
							editCharacterName.setText(characterName);
						}
					}
				})
				.show();
	}

	// ==================== 启动功能 ====================

	/**
	 * 启动当前聚焦的功能
	 */
	private void startCurrentFunction() {
		if (currentRunningService != null) {
			return;
		}

		Context context = getContext();
		Intent intent;

		switch (currentFocusFunction) {
			case FUNC_ARENA_BATTLE:
				// 保存参数
				saveArenaParams();
				intent = new Intent(context, AutoArenaService.class);
				intent.putExtra(AutoArenaService.ARENA_BATTLE_TAG, AutoArenaService.ARENA_BATTLE_START);
				context.startService(intent);
				break;

			case FUNC_RAID_GACHA:
				// 保存参数（含轮间延时基数，写入 SharedPreferences）
				saveRaidGachaParams();
				intent = new Intent(context, AutoRaidGachaService.class);
				intent.putExtra(AutoRaidGachaService.RAID_GACHA_TAG, AutoRaidGachaService.RAID_GACHA_START);
				context.startService(intent);
				break;

			case FUNC_RAID_CLIMB:
				// 保存参数
				saveRaidClimbParams();
				intent = new Intent(context, AutoRaidClimbService.class);
				intent.putExtra(AutoRaidClimbService.RAID_CLIMB_TAG, AutoRaidClimbService.RAID_CLIMB_START);
				context.startService(intent);
				break;

			case FUNC_CARD_UPGRADE:
				// 保存参数
				saveCardUpgradeParams();
				intent = new Intent(context, AutoCardUpgradeService.class);
				intent.putExtra(AutoCardUpgradeService.CARD_UPGRADE_TAG, AutoCardUpgradeService.CARD_UPGRADE_START);
				context.startService(intent);
				break;

			case FUNC_PRESENT_CHARACTER:
				// 校验参数
				String charName = editCharacterName.getText().toString().trim();
				if (charName.isEmpty()) {
					Toast.makeText(getContext(), R.string.hint_character_name_required, Toast.LENGTH_SHORT).show();
					return;
				}
				// 保存参数
				AppSettings.setCharacterName(getContext(), charName);
				intent = new Intent(context, AutoPresentCharacterService.class);
				intent.putExtra(AutoPresentCharacterService.PRESENT_CHARACTER_TAG, AutoPresentCharacterService.PRESENT_CHARACTER_START);
				context.startService(intent);
				break;

			case FUNC_PRESENT_BATCH:
				// 保存参数
				savePresentBatchParams();
				intent = new Intent(context, AutoPresentBatchService.class);
				intent.putExtra(AutoPresentBatchService.PRESENT_BATCH_TAG, AutoPresentBatchService.PRESENT_BATCH_START);
				context.startService(intent);
				break;

			default:
				break;
		}
	}

	/**
	 * 保存竞技场参数
	 */
	private void saveArenaParams() {
		String arenaIdStr = editArenaId.getText().toString().trim();
		if (!arenaIdStr.isEmpty()) {
			try {
				AppSettings.setArenaId(getContext(), Integer.parseInt(arenaIdStr));
			} catch (NumberFormatException e) {
				// 忽略无效输入
			}
		}
	}

	/**
	 * 保存卡牌升阶参数
	 */
	private void saveCardUpgradeParams() {
		String cardIds = editCardUpgradeIds.getText().toString().trim();
		AppSettings.setCardUpgradeIdList(getContext(), cardIds);
	}

	/**
	 * 保存批量领取礼物参数
	 */
	private void savePresentBatchParams() {
		String excludeName = editExcludeName.getText().toString().trim();
		AppSettings.setExcludeName(getContext(), excludeName);

		String maxCountStr = editMaxCount.getText().toString().trim();
		if (!maxCountStr.isEmpty()) {
			try {
				AppSettings.setMaxCount(getContext(), Integer.parseInt(maxCountStr));
			} catch (NumberFormatException e) {
				// 忽略无效输入
			}
		}
	}

	/**
	 * 保存 Event 抽卡参数。raidId 为核心字段：UI 被清空时沿用已保存值，不把 raid_id 写成 null；
	 * 轮间延时与设置页共享同一份配置
	 */
	private void saveRaidGachaParams() {
		String raidId = editRaidId.getText().toString().trim();
		AppSettings.setRaidId(getContext(), raidId.isEmpty() ? AppSettings.getRaidId(getContext()) : raidId);

		AppSettings.setSleepBaseMs(getContext(), getSleepBaseMsFromInput());
	}

	/**
	 * 保存 Event 爬楼参数。raidId 为核心字段：UI 被清空时沿用已保存值，不把 raid_id 写成 null
	 */
	private void saveRaidClimbParams() {
		String raidId = editRaidId.getText().toString().trim();
		AppSettings.setRaidId(getContext(), raidId.isEmpty() ? AppSettings.getRaidId(getContext()) : raidId);
	}

	/**
	 * 读取聚焦态的轮间延时（毫秒）。点击[开始]时写入 SharedPreferences，空输入或非法值回退默认值
	 */
	private int getSleepBaseMsFromInput() {
		String sleepBaseStr = editSleepBase.getText().toString().trim();
		if (sleepBaseStr.isEmpty()) {
			return AutoRaidGacha.DEFAULT_SLEEP_BASE_MS;
		}
		try {
			int sleepBaseMs = Integer.parseInt(sleepBaseStr);
			return sleepBaseMs >= 0 ? sleepBaseMs : AutoRaidGacha.DEFAULT_SLEEP_BASE_MS;
		} catch (NumberFormatException e) {
			return AutoRaidGacha.DEFAULT_SLEEP_BASE_MS;
		}
	}

	// ==================== 状态更新 ====================

	/**
	 * 更新所有状态（聚焦态 + 列表态）
	 */
	private void updateStates() {
		updateFocusState();
		if (currentFocusFunction == null) {
			refreshFunctionList();
		}
	}

	/**
	 * 更新聚焦态的运行状态显示
	 */
	private void updateFocusState() {
		if (currentFocusFunction == null) {
			return;
		}

		String serviceName = funcIdToServiceName(currentFocusFunction);
		if (serviceName != null && serviceName.equals(currentRunningService)) {
			// 当前聚焦的功能正在运行：第二行直接展示运行详情（无详情时回退为「运行中」）
			String statusText = currentRunningDetail != null
					? currentRunningDetail : getString(R.string.status_running);
			textFocusStatus.setText(statusText);
			btnFocusStart.setEnabled(false);
			btnFocusStart.setText(R.string.status_running);
			btnBack.setEnabled(false);
		} else if (currentRunningService != null) {
			// 其他功能正在运行
			textFocusStatus.setText(getString(R.string.hint_blocked_by_other, getServiceDisplayName(currentRunningService)));
			btnFocusStart.setEnabled(false);
			btnBack.setEnabled(false);
		} else {
			// 空闲
			textFocusStatus.setText(R.string.status_not_running);
			btnFocusStart.setEnabled(true);
			btnFocusStart.setText(R.string.btn_start);
			btnBack.setEnabled(true);
		}

		// 运行中禁止进入筛选页（避免与运行中的任务并发请求同一会话）
		btnFilterCardUpgrade.setEnabled(null == currentRunningService);
	}

	/**
	 * 从 SharedPreferences 恢复运行状态
	 */
	private void restoreRunningState() {
		String runningService = AppSettings.getRunningServiceChecked(getContext());
		if (runningService != null) {
			currentRunningService = runningService;
		} else {
			currentRunningService = null;
		}
		currentRunningDetail = null;
		updateStates();
	}

	// ==================== 辅助方法 ====================

	/**
	 * 判断当前聚焦的功能是否正在运行
	 */
	private boolean isCurrentFunctionRunning() {
		if (currentRunningService == null || currentFocusFunction == null) {
			return false;
		}
		return currentRunningService.equals(funcIdToServiceName(currentFocusFunction));
	}

	private void addLog(String text) {
		logAdapter.addFirst(text);
	}

	/**
	 * 功能标识 → 服务名称映射
	 */
	private String funcIdToServiceName(String funcId) {
		switch (funcId) {
			case FUNC_ARENA_BATTLE:
				return MainUIControl.SERVICE_ARENA;
			case FUNC_RAID_GACHA:
				return MainUIControl.SERVICE_RAID_GACHA;
			case FUNC_RAID_CLIMB:
				return MainUIControl.SERVICE_RAID_CLIMB;
			case FUNC_CARD_UPGRADE:
				return MainUIControl.SERVICE_CARD_UPGRADE;
			case FUNC_PRESENT_CHARACTER:
				return MainUIControl.SERVICE_PRESENT_CHARACTER;
			case FUNC_PRESENT_BATCH:
				return MainUIControl.SERVICE_PRESENT_BATCH;
			default:
				return null;
		}
	}

	/**
	 * 获取功能的显示名称
	 */
	private String getFunctionDisplayName(String funcId) {
		switch (funcId) {
			case FUNC_ARENA_BATTLE:
				return getString(R.string.action_arena_battle);
			case FUNC_RAID_GACHA:
				return getString(R.string.action_raid_gacha);
			case FUNC_RAID_CLIMB:
				return getString(R.string.action_raid_climb);
			case FUNC_CARD_UPGRADE:
				return getString(R.string.action_card_upgrade);
			case FUNC_PRESENT_CHARACTER:
				return getString(R.string.action_present_character);
			case FUNC_PRESENT_BATCH:
				return getString(R.string.action_present_batch);
			default:
				return funcId;
		}
	}

	/**
	 * 获取服务名称对应的显示名称
	 */
	private String getServiceDisplayName(String serviceName) {
		if (MainUIControl.SERVICE_ARENA.equals(serviceName)) {
			return getString(R.string.action_arena_battle);
		} else if (MainUIControl.SERVICE_RAID_GACHA.equals(serviceName)) {
			return getString(R.string.action_raid_gacha);
		} else if (MainUIControl.SERVICE_RAID_CLIMB.equals(serviceName)) {
			return getString(R.string.action_raid_climb);
		} else if (MainUIControl.SERVICE_CARD_UPGRADE.equals(serviceName)) {
			return getString(R.string.action_card_upgrade);
		} else if (MainUIControl.SERVICE_PRESENT_CHARACTER.equals(serviceName)) {
			return getString(R.string.action_present_character);
		} else if (MainUIControl.SERVICE_PRESENT_BATCH.equals(serviceName)) {
			return getString(R.string.action_present_batch);
		} else if (MainUIControl.SERVICE_SIMPLE_API.equals(serviceName)) {
			return getString(R.string.service_simple_api);
		}
		return serviceName;
	}
}
