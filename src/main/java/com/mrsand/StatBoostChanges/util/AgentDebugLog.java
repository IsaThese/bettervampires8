package com.mrsand.StatBoostChanges.util;

import java.io.FileWriter;
import java.io.PrintWriter;
import java.io.StringWriter;

/**
 * Session NDJSON debug logger. Do not log secrets/PII.
 */
public final class AgentDebugLog {

	private static final String PATH =
			"c:\\Users\\isaac\\IdeaProjects\\bettervampires8\\.cursor\\debug-690055.log";

	private AgentDebugLog() {}

	public static void log(String hypothesisId, String location, String message, String dataJson) {
		// #region agent log
		try {
			FileWriter fw = new FileWriter(PATH, true);
			fw.write("{\"sessionId\":\"690055\",\"runId\":\"bind-post\",\"hypothesisId\":\"" + hypothesisId
					+ "\",\"location\":\"" + esc(location) + "\",\"message\":\"" + esc(message)
					+ "\",\"data\":" + (dataJson == null ? "{}" : dataJson)
					+ ",\"timestamp\":" + System.currentTimeMillis() + "}\n");
			fw.close();
		} catch (Throwable ignored) {
		}
		// #endregion
	}

	public static void logThrowable(String hypothesisId, String location, String message, Throwable t) {
		StringWriter sw = new StringWriter();
		if (t != null) {
			t.printStackTrace(new PrintWriter(sw));
		}
		String stack = esc(sw.toString());
		if (stack.length() > 3500) {
			stack = stack.substring(0, 3500);
		}
		String type = t == null ? "null" : t.getClass().getName();
		String causeType = (t != null && t.getCause() != null) ? t.getCause().getClass().getName() : "none";
		String causeMsg = (t != null && t.getCause() != null) ? esc(String.valueOf(t.getCause().getMessage())) : "";
		log(hypothesisId, location, message,
				"{\"exType\":\"" + type + "\",\"exMsg\":\"" + esc(t == null ? "" : String.valueOf(t.getMessage()))
						+ "\",\"causeType\":\"" + causeType + "\",\"causeMsg\":\"" + causeMsg
						+ "\",\"stack\":\"" + stack + "\"}");
	}

	private static String esc(String s) {
		if (s == null) return "";
		return s.replace("\\", "\\\\").replace("\"", "\\\"").replace("\n", "\\n").replace("\r", "").replace("\t", "\\t");
	}
}
