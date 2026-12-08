package cn.lucifer.voltagesusropngapp.util;

import android.os.Bundle;
import cn.lucifer.voltagesusropngapp.ui.MainUIControl;

public final class MainUIUtils {
	public static MainUIControl mainUIControl;

	public static void changeUiName(int uiId, String name) {
		mainUIControl.changeUiName(uiId, name);
	}

	/**
	 * 发送服务运行状态广播
	 */
	public static void sendStatus(String status, String serviceName, String detail) {
		if (mainUIControl != null) {
			mainUIControl.sendStatus(status, serviceName, detail);
		}
	}

	/**
	 * 发送停止广播
	 */
	public static void sendStop() {
		if (mainUIControl != null) {
			mainUIControl.sendStop();
		}
	}

	/**
	 * 发送通用单接口查询的结果广播
	 */
	public static void sendSimpleApiResult(long requestId, boolean success, String message, Bundle data) {
		if (mainUIControl != null) {
			mainUIControl.sendSimpleApiResult(requestId, success, message, data);
		}
	}
}
