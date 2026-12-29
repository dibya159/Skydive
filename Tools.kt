package com.sky.agent

import android.accessibilityservice.AccessibilityService as A
import org.json.JSONObject

class Tool(val name: String, val help: String, val exec: (AgentService, JSONObject) -> String)

// New phone ability: write it in a new file and add one line here
val tools = listOf(
    Tool("open", """{"app":"name"}""") { s, a -> s.open(a.getString("app")) },
    Tool("tap", """{"id":0}""") { s, a -> s.tap(a.getInt("id")) },
    Tool("type", """{"id":0,"text":""}""") { s, a -> s.type(a.getInt("id"), a.getString("text")) },
    Tool("scroll", """{"id":0,"down":true}""") { s, a -> s.scroll(a.getInt("id"), a.optBoolean("down", true)) },
    Tool("back", "{}") { s, _ -> s.performGlobalAction(A.GLOBAL_ACTION_BACK).toString() },
    Tool("home", "{}") { s, _ -> s.performGlobalAction(A.GLOBAL_ACTION_HOME).toString() },
    Tool("wait", "{}") { _, _ -> Thread.sleep(2000); "waited" },
)
