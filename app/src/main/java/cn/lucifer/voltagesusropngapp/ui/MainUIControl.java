package cn.lucifer.voltagesusropngapp.ui;

import android.content.Context;
import android.content.Intent;
import android.os.Bundle;

/**
 * MainActivity 的UI 控制器
 */
public class MainUIControl {
	public static final String UI_RECEIVER_ACTION = "lcf.main.ui";

	public final static String EXTRA_UI_ID = "ui.id";
	public final static String EXTRA_UI_NAME = "ui.name";
	public final static String EXTRA_UI_TYPE = "ui.type";

	/**
	 * 停止广播 Action
	 */
	public static final String STOP_RECEIVER_ACTION = "lcf.main.stop";

	/**
	 * 状态广播 Action
	 */
	public static final String STATUS_RECEIVER_ACTION = "lcf.main.status";

	public final static String EXTRA_STATUS = "status";
	public final static String EXTRA_SERVICE_NAME = "service.name";
	public final static String EXTRA_DETAIL = "status.detail";

	/**
	 * 状态值
	 */
	public static final String STATUS_RUNNING = "running";
	public static final String STATUS_STOPPED = "stopped";

	/**
	 * 通用单接口查询的结果广播
	 */
	public static final String SIMPLE_API_RESULT_ACTION = "lcf.main.simple_api.result";
	public static final String EXTRA_SIMPLE_API_REQUEST_ID = "simple_api.request_id";
	public static final String EXTRA_SIMPLE_API_SUCCESS = "simple_api.success";
	public static final String EXTRA_SIMPLE_API_MESSAGE = "simple_api.message";
	public static final String EXTRA_SIMPLE_API_DATA = "simple_api.data";

	/**
	 * 服务名称
	 */
	public static final String SERVICE_ARENA = "arena";
	public static final String SERVICE_CARD_UPGRADE = "card_upgrade";
	public static final String SERVICE_PRESENT_CHARACTER = "present_character";
	public static final String SERVICE_PRESENT_BATCH = "present_batch";
	public static final String SERVICE_RAID_GACHA = "raid_gacha";
	public static final String SERVICE_RAID_CLIMB = "raid_climb";

	/**
	 * 通用单接口查询服务（一次性查询，与功能任务共用运行互斥标志）
	 */
	public static final String SERVICE_SIMPLE_API = "simple_api";

	private Context context;

	public MainUIControl(Context context) {
		this.context = context;
	}

	public void changeUiName(int uiId, String name) {
		Intent intent = new Intent(UI_RECEIVER_ACTION);
		intent.putExtra(EXTRA_UI_ID, uiId);
		intent.putExtra(EXTRA_UI_NAME, name);
		intent.putExtra(EXTRA_UI_TYPE, UITypeEnum.MenuItem);
		context.sendBroadcast(intent);
	}

	/**
	 * 发送服务运行状态广播
	 */
	public void sendStatus(String status, String serviceName, String detail) {
		Intent intent = new Intent(STATUS_RECEIVER_ACTION);
		intent.putExtra(EXTRA_STATUS, status);
		intent.putExtra(EXTRA_SERVICE_NAME, serviceName);
		intent.putExtra(EXTRA_DETAIL, detail);
		context.sendBroadcast(intent);
	}

	/**
	 * 发送停止广播
	 */
	public void sendStop() {
		Intent intent = new Intent(STOP_RECEIVER_ACTION);
		context.sendBroadcast(intent);
	}

	/**
	 * 发送通用单接口查询的结果广播
	 *
	 * @param requestId 请求标识，由调用方生成，服务原样回传
	 * @param success   成功标志
	 * @param message   失败信息；成功时为 null
	 * @param data      动作返回的数据；失败时为 null
	 */
	public void sendSimpleApiResult(long requestId, boolean success, String message, Bundle data) {
		Intent intent = new Intent(SIMPLE_API_RESULT_ACTION);
		intent.putExtra(EXTRA_SIMPLE_API_REQUEST_ID, requestId);
		intent.putExtra(EXTRA_SIMPLE_API_SUCCESS, success);
		intent.putExtra(EXTRA_SIMPLE_API_MESSAGE, message);
		intent.putExtra(EXTRA_SIMPLE_API_DATA, data);
		context.sendBroadcast(intent);
	}
}
