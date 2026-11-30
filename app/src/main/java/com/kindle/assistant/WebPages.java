package com.kindle.assistant;

import java.util.List;

/** HTTP 服务提供的门户页与待办页。 */
final class WebPages {

    private WebPages() {
    }

    static String portal(String baseUrl) {
        String mcp = mcpUrl(baseUrl);
        return "<!doctype html><html lang=\"zh-CN\"><head><meta charset=\"utf-8\">"
                + "<meta name=\"viewport\" content=\"width=device-width,initial-scale=1\">"
                + "<title>Kindle助手</title><style>"
                + "*{box-sizing:border-box}body{margin:0;min-height:100vh;background:#eef1f4;"
                + "color:#1a1a1a;font-family:system-ui,-apple-system,'Segoe UI',sans-serif;"
                + "display:flex;align-items:flex-start;justify-content:center;padding:28px 16px}"
                + ".wrap{width:100%;max-width:520px}h1{font-size:24px;margin:0 0 6px}"
                + ".sub{color:#6b7280;font-size:14px;margin:0 0 22px}"
                + "a.card{display:block;background:#fff;border:2px solid #111;border-radius:16px;"
                + "padding:28px;margin-bottom:16px;text-decoration:none;color:#111;"
                + "box-shadow:0 8px 30px rgba(0,0,0,.06)}"
                + "a.card b{display:block;font-size:21px}a.card span{display:block;margin-top:8px;"
                + "font-size:14px;color:#6b7280}"
                + "</style></head><body><div class=\"wrap\"><h1>Kindle助手</h1>"
                + "<p class=\"sub\">选择要使用的功能</p>"
                + "<a class=\"card\" href=\"/upload.html\"><b>上传图片</b>"
                + "<span>手机选图后发送到 Kindle，可选择或新建文件夹</span></a>"
                + "<a class=\"card\" href=\"/gallery.html\"><b>管理图片</b>"
                + "<span>查看、移动、删除图片，单张或批量管理标签</span></a>"
                + "<a class=\"card\" href=\"/todo\"><b>待办事项</b>"
                + "<span>添加、修改、删除待办，标记完成或恢复</span></a>"
                + "<a class=\"card\" href=\"/ai.html\"><b>AI 助手操作指南</b>"
                + "<span>在电脑端 AI 助手里用对话管理 Kindle。端点 "
                + escapeHtml(mcp) + "，点开看配置步骤</span></a>"
                + "</div></body></html>";
    }

    /** 把门户地址转成 MCP 端点，例如 http://192.168.31.192:8088/ -> .../mcp */
    private static String mcpUrl(String baseUrl) {
        String base = baseUrl == null ? "" : baseUrl.trim();
        while (base.endsWith("/")) {
            base = base.substring(0, base.length() - 1);
        }
        return base + "/mcp";
    }

    /** 电脑端 AI 助手接入引导页：添加 MCP、启用/信任、发指令示例。 */
    static String aiGuide(String baseUrl) {
        String mcp = mcpUrl(baseUrl);
        String addInstruction = "请把下面这个 MCP 服务器添加到你的 MCP 配置里，"
                + "用你自己支持的方式（配置文件、设置界面或命令行都可以）："
                + "名称 kindle-assistant，传输类型 Streamable HTTP，URL " + mcp
                + "，目前无需鉴权。不要覆盖已有的服务器。"
                + "添加完成后告诉我需要怎样启用或信任它。";

        StringBuilder h = new StringBuilder();
        h.append("<!doctype html><html lang=\"zh-CN\"><head><meta charset=\"utf-8\">")
                .append("<meta name=\"viewport\" content=\"width=device-width,initial-scale=1\">")
                .append("<title>AI 助手操作指南 · Kindle助手</title><style>")
                .append("*{box-sizing:border-box}body{margin:0;min-height:100vh;background:#eef1f4;")
                .append("color:#1a1a1a;font-family:system-ui,-apple-system,'Segoe UI',sans-serif;")
                .append("display:flex;align-items:flex-start;justify-content:center;padding:8px 14px}")
                .append(".wrap{width:100%;max-width:680px}h1{font-size:23px;margin:0 0 6px}")
                .append(".sub{color:#6b7280;font-size:14px;margin:0 0 18px;line-height:1.6}")
                .append(".card{background:#fff;border-radius:14px;padding:18px 20px;margin-bottom:16px;")
                .append("box-shadow:0 6px 22px rgba(0,0,0,.06)}")
                .append(".card h2{font-size:18px;margin:0 0 12px}")
                .append(".card h2 i{display:inline-block;width:26px;height:26px;line-height:26px;")
                .append("text-align:center;background:#111;color:#fff;border-radius:50%;font-style:normal;")
                .append("font-size:14px;margin-right:8px}")
                .append(".card p{font-size:14px;line-height:1.7;margin:8px 0;color:#374151}")
                .append(".box{margin:10px 0}")
                .append(".cmd{width:100%;padding:12px;border:1px solid #b8bec6;border-radius:10px;")
                .append("font-size:14px;line-height:1.6;color:#111;background:#fafbfc;")
                .append("word-break:break-word;overflow-wrap:break-word;white-space:pre-wrap}")
                .append("button.copy{display:block;margin:8px 0 0 auto;padding:7px 12px;")
                .append("border:1px solid #111;border-radius:8px;background:#111;color:#fff;")
                .append("font-size:13px;font-weight:600;cursor:pointer}")
                .append(".tag{display:inline-block;padding:2px 8px;border-radius:6px;background:#eef1f4;")
                .append("color:#374151;font-size:12px;margin-right:6px}")
                .append(".example{margin:8px 0 0;padding:10px 12px;border:1px solid #e5e7eb;")
                .append("border-radius:10px;background:#fff}")
                .append(".example:first-of-type{margin-top:0}")
                .append(".example span{display:block;font-size:14px;color:#111;line-height:1.5;")
                .append("word-break:break-all;margin-bottom:6px}")
                .append(".example button{padding:5px 10px;border:1px solid #111;border-radius:7px;")
                .append("background:#fff;color:#111;font-size:12px;cursor:pointer}")
                .append("code{background:#eef1f4;padding:1px 5px;border-radius:4px;font-size:13px}")
                .append(".warn{background:#fff8e6;border-left:4px solid #d99b00}")
                .append(".pageHead{position:relative;display:flex;align-items:center;justify-content:center;min-height:46px;margin:0 0 16px}")
                .append(".pageHead h1{font-family:inherit;font-size:18px;font-weight:600;color:#111827;margin:0;text-align:center}")
                .append(".backIcon{position:absolute;left:0;top:50%;transform:translateY(-50%);width:36px;height:36px;")
                .append("display:flex;align-items:center;justify-content:center;border:1px solid #e5e7eb;border-radius:10px;")
                .append("background:#fff;color:#374151;text-decoration:none;box-shadow:0 1px 3px rgba(17,24,39,.05)}")
                .append(".backIcon:hover{background:#f5f6ff;color:#4f46e5;border-color:#c7d2fe}")
                .append(".backIcon svg{width:20px;height:20px;fill:none;stroke:currentColor;stroke-width:2;stroke-linecap:round;stroke-linejoin:round}")
                .append("</style></head><body><div class=\"wrap\">")
                .append("<div class=\"pageHead\"><a class=\"backIcon\" href=\"/\" title=\"返回功能选择\" aria-label=\"返回功能选择\">")
                .append("<svg viewBox=\"0 0 24 24\" aria-hidden=\"true\"><path d=\"M19 12H5\"/><path d=\"M12 19l-7-7 7-7\"/></svg>")
                .append("</a><h1>用 AI 助手操作 Kindle助手</h1></div>")
                .append("<p class=\"sub\">在<b>电脑上的 AI 助手</b>里配置一次，之后直接用对话就能管理 Kindle 的"
                        + "待办、图片、计时和台历。手机浏览器打开本页也能看，但添加服务和发指令都在电脑端完成。"
                        + "服务地址会随设备自动变化，下面的地址已是本机实际地址。</p>");

        // 步骤 1
        h.append("<div class=\"card\"><h2><i>1</i>添加 MCP 服务器</h2>")
                .append("<p><span class=\"tag\">推荐 · WorkBuddy</span>"
                        + "复制下面整段指令，发给电脑端 WorkBuddy，它会自动写入配置（不覆盖已有服务器），"
                        + "并告诉你下一步怎么启用或信任。</p>")
                .append("<div class=\"box\"><div class=\"cmd\" id=\"addCmd\">")
                .append(escapeHtml(addInstruction))
                .append("</div><button class=\"copy\" onclick=\"copyText('addCmd',this)\">复制指令</button></div>")
                .append("<p><span class=\"tag\">豆包用户</span>"
                        + "普通豆包 App 不支持 MCP，请用<b>豆包工作版</b>（桌面端）并<b>手动添加</b>："
                        + "在设置里找到 MCP 服务器管理，点添加，选择「Streamable HTTP」，"
                        + "名称填 <code>kindle-assistant</code>，URL 填 <code>")
                .append(escapeHtml(mcp))
                .append("</code>，保存即可。其他 AI 助手若不支持对话添加，也用同样的信息手动填写。</p>")
                .append("</div>");

        // 步骤 2
        h.append("<div class=\"card\"><h2><i>2</i>启用或信任 MCP 服务</h2>")
                .append("<p><b>WorkBuddy：</b>添加后按它的提示点「信任 / 启用」；若没自动提示，"
                        + "到连接器（自定义 MCP 服务器）管理里找到 <code>kindle-assistant</code>，"
                        + "开启并信任，然后重开一个对话。</p>")
                .append("<p><b>豆包工作版：</b>在 MCP 服务器列表里把 <code>kindle-assistant</code> 的开关打开；"
                        + "首次调用时如弹出授权提示，确认允许即可。</p>")
                .append("<p>如果 AI 说找不到工具，让它重新列一次工具，或重启助手再试。目前无需鉴权，"
                        + "仅限这台 Kindle 所在的局域网使用。</p>")
                .append("</div>");

        // 步骤 3
        h.append("<div class=\"card\"><h2><i>3</i>在 AI 助手里发指令（举例）</h2>")
                .append("<p>下面是一些可以直接发的指令，点「复制」发给电脑端 AI 助手即可。</p>");
        String[] examples = {
                "列出我 Kindle 上所有未完成的待办",
                "添加一条待办：明天上午十点交材料",
                "把「单词书写」标记为已完成",
                "给「阅读打卡」累加 25 分钟耗时",
                "列出 Kindle 上已接收的图片",
                "开始一个 25 分钟的计时，关联到「计算小能手」",
                "把电子台历的城市改成上海市",
                "看一下 Kindle 的服务状态，现在有几个待办"
        };
        for (int i = 0; i < examples.length; i++) {
            h.append("<div class=\"example\"><span>").append(escapeHtml(examples[i]))
                    .append("</span><button onclick=\"copyExample(this)\">复制</button></div>");
        }
        h.append("</div>");

        h.append("<div class=\"card warn\"><p><b>安全提示：</b>该接口能读写设备上的待办、图片、计时和台历，"
                + "无鉴权、仅局域网可用。不要把 8088 端口暴露到公网；需要口令时可用 "
                + "<code>mcp_set_token</code> 工具开启 Bearer 认证。</p></div>");

        h.append("<script>")
                .append("function doCopy(text,btn){var ok=false;")
                .append("try{if(navigator.clipboard&&window.isSecureContext){navigator.clipboard.writeText(text);ok=true;}}catch(e){}")
                .append("if(!ok){var t=document.createElement('textarea');t.value=text;")
                .append("t.style.position='fixed';t.style.left='-9999px';document.body.appendChild(t);")
                .append("t.select();try{ok=document.execCommand('copy');}catch(e){}document.body.removeChild(t);}")
                .append("var old=btn.textContent;btn.textContent=ok?'已复制 ✓':'请手动复制';")
                .append("setTimeout(function(){btn.textContent=old;},1800);}")
                .append("function copyText(id,btn){doCopy(document.getElementById(id).textContent,btn);}")
                .append("function copyExample(btn){doCopy(btn.parentNode.querySelector('span').textContent,btn);}")
                .append("</script></div></body></html>");
        return h.toString();
    }

    /** 手机浏览器图片管理页：文件夹浏览、查看、移动、删除、单张/批量标签。 */
    static String gallery() {
        StringBuilder h = new StringBuilder();
        h.append("<!doctype html><html lang=\"zh-CN\"><head><meta charset=\"utf-8\">")
                .append("<meta name=\"viewport\" content=\"width=device-width,initial-scale=1\">")
                .append("<title>图片管理 · Kindle助手</title><style>")
                .append("*{box-sizing:border-box}body{margin:0;min-height:100vh;background:#f4f6fa;")
                .append("color:#1f2937;font-family:system-ui,-apple-system,'Segoe UI',sans-serif;")
                .append("display:flex;align-items:flex-start;justify-content:center;padding:8px 12px 40px}")
                .append(".wrap{width:100%;max-width:780px}")
                .append("h1{font-size:22px;margin:6px 0 18px;font-weight:750;letter-spacing:-.4px;color:#111827}")
                .append(".pageHead{position:relative;display:flex;align-items:center;justify-content:center;min-height:46px;margin:0 0 16px}")
                .append(".pageHead h1{font-family:inherit;font-size:18px;font-weight:600;color:#111827;margin:0;text-align:center}")
                .append(".backIcon{position:absolute;left:0;top:50%;transform:translateY(-50%);width:36px;height:36px;")
                .append("display:flex;align-items:center;justify-content:center;border:1px solid #e5e7eb;border-radius:10px;")
                .append("background:#fff;color:#374151;text-decoration:none;box-shadow:0 1px 3px rgba(17,24,39,.05)}")
                .append(".backIcon:hover{background:#f5f6ff;color:#4f46e5;border-color:#c7d2fe}")
                .append(".backIcon svg{width:20px;height:20px;fill:none;stroke:currentColor;stroke-width:2;stroke-linecap:round;stroke-linejoin:round}")
                .append(".back:hover{color:#4f46e5;border-color:#c7d2fe}")
                .append(".card{background:#fff;border-radius:16px;padding:16px;margin-bottom:14px;")
                .append("box-shadow:0 4px 18px rgba(17,24,39,.05);border:1px solid #eef0f4}")
                .append(".row{display:flex;gap:8px;align-items:center;margin-bottom:10px;flex-wrap:wrap}")
                .append(".tagSearchWrap{position:relative;flex:1;min-width:160px}")
                .append(".tagSearchWrap input{width:100%}")
                .append(".tagSuggest{display:none;position:absolute;left:0;right:0;top:calc(100% + 4px);z-index:12;")
                .append("background:#fff;border:1px solid #e5e7eb;border-radius:10px;box-shadow:0 8px 24px rgba(17,24,39,.14);")
                .append("max-height:44vh;overflow:auto;padding:5px}")
                .append(".tagSuggestItem{padding:9px 11px;font-size:13.5px;color:#374151;border-radius:7px;cursor:pointer}")
                .append(".tagSuggestItem:hover{background:#f5f6ff;color:#4f46e5}")
                .append(".tagSuggestEmpty{padding:10px;color:#9ca3af;font-size:12.5px}")
                .append(".row:last-child{margin-bottom:0}")
                .append("select,input[type=text]{min-width:0;padding:10px 12px;border:1px solid #dfe3e8;")
                .append("border-radius:9px;font-size:14px;background:#fafbfc;color:#1f2937;outline:none}")
                .append("select:focus,input[type=text]:focus{border-color:#6366f1;box-shadow:0 0 0 3px rgba(99,102,241,.12);background:#fff}")
                .append("select{flex:1}input[type=text]{flex:1}")
                .append("button{padding:9px 14px;border:1px solid #e5e7eb;border-radius:9px;background:#fff;")
                .append("color:#374151;font-size:13px;font-weight:600;cursor:pointer;white-space:nowrap}")
                .append("button:hover{border-color:#c7d2fe;color:#4f46e5;background:#f5f6ff}")
                .append("button.primary{background:#4f46e5;color:#fff;border-color:#4f46e5}")
                .append("button.primary:hover{background:#4338ca;border-color:#4338ca;color:#fff}")
                .append("button.danger{border-color:#fecaca;color:#dc2626}")
                .append("button.danger:hover{background:#fef2f2;border-color:#fca5a5;color:#b91c1c}")
                .append("button:disabled{border-color:#eef0f2;color:#c0c5cd;background:#fafbfc;cursor:default}")
                .append("button:disabled:hover{border-color:#eef0f2;color:#c0c5cd;background:#fafbfc}")
                .append(".hint{color:#8b93a1;font-size:12px}")
                .append(".titleRow{display:flex;align-items:center;margin:6px 0 18px}")
                .append(".cardMoreWrap{position:absolute;top:6px;right:6px;z-index:4}")
                .append(".cardMore{width:27px;height:27px;padding:0;border-radius:8px;border:1px solid #e5e7eb;")
                .append("background:rgba(255,255,255,.94);color:#6b7280;font-size:15px;line-height:1;box-shadow:0 1px 3px rgba(0,0,0,.08)}")
                .append(".cardMenu{display:none;position:absolute;right:0;top:30px;z-index:6;background:#fff;")
                .append("border:1px solid #e5e7eb;border-radius:10px;box-shadow:0 8px 24px rgba(17,24,39,.16);padding:5px;min-width:112px}")
                .append(".cardMenu button{display:block;width:100%;text-align:left;border:0;background:transparent;")
                .append("padding:8px 10px;border-radius:7px;font-size:12.5px;color:#374151}")
                .append(".cardMenu button:hover{background:#f5f6ff;color:#4f46e5}")
                .append(".cardMenu button.danger{color:#dc2626}")
                .append(".grid{display:grid;grid-template-columns:repeat(auto-fill,minmax(150px,1fr));gap:12px}")
                .append(".cell{position:relative;background:#fff;border-radius:14px;padding:9px;overflow:hidden;")
                .append("box-shadow:0 3px 12px rgba(17,24,39,.05);border:1px solid #eef0f4;transition:transform .15s,box-shadow .15s}")
                .append(".cell:hover{transform:translateY(-2px);box-shadow:0 8px 20px rgba(17,24,39,.1)}")
                .append(".cell.selected{border-color:#6366f1;box-shadow:0 0 0 2px rgba(99,102,241,.35)}")
                .append(".thumbWrap{position:relative;text-align:center;background:#f1f3f7;border-radius:10px;overflow:hidden}")
                .append(".cell,.thumbWrap{-webkit-touch-callout:none;-webkit-user-select:none;user-select:none}")
                .append(".thumbWrap img{display:block;width:100%;height:135px;object-fit:cover;cursor:zoom-in;background:#eef1f5;")
                .append("pointer-events:none;-webkit-touch-callout:none;-webkit-user-select:none;user-select:none}")
                .append(".pick{display:none;position:absolute;top:7px;left:7px;width:20px;height:20px;z-index:2;accent-color:#4f46e5;cursor:pointer;filter:drop-shadow(0 1px 2px rgba(0,0,0,.2))}")
                .append(".selecting .pick{display:block}")
                .append(".name{font-size:12.5px;color:#374151;margin-top:8px;white-space:nowrap;")
                .append("overflow:hidden;text-overflow:ellipsis;font-weight:500}")
                .append(".tags{display:flex;flex-wrap:wrap;gap:4px;margin-top:6px;min-height:17px}")
                .append(".tag{display:inline-block;padding:2px 7px;border-radius:6px;background:#eef2ff;")
                .append("color:#4f46e5;font-size:10.5px;font-weight:600}")
                .append(".cellBtns{display:flex;gap:5px;margin-top:9px}")
                .append(".cellBtns button{flex:1;padding:6px 2px;font-size:11.5px;border-radius:7px;background:#fafbfc;border-color:#eef0f4}")
                .append(".empty{text-align:center;color:#9ca3af;padding:44px 0;font-size:14px}")
                .append(".crumbBar{display:flex;gap:3px;align-items:center;flex-wrap:wrap;min-width:0;margin-bottom:12px}")
                .append(".crumb{padding:6px 11px;font-size:13px;border:1px solid #e5e7eb;border-radius:8px;background:#fafbfc;color:#4b5563}")
                .append(".crumb:hover{border-color:#c7d2fe;color:#4f46e5;background:#f5f6ff}")
                .append(".crumb.cur{border-color:#4f46e5;background:#4f46e5;color:#fff}")
                .append(".sep{color:#c0c5cd;font-size:13px;margin:0 1px}")
                .append(".treeRow{padding:11px 10px;font-size:14px;border-radius:8px;cursor:pointer;color:#374151}")
                .append(".treeRow:hover{background:#f5f6ff;color:#4f46e5}")
                .append(".treeRow.cur{background:#4f46e5;color:#fff}")
                .append("#moveTree{display:none;width:100%;max-height:42vh;overflow:auto;margin-top:8px;border:1px solid #eef0f4;border-radius:10px;background:#fff}")
                .append(".picker{display:flex;align-items:center;width:100%;justify-content:flex-start;background:#fafbfc;text-align:left}")
                .append(".folderCell{cursor:pointer;overflow:visible}")
                .append(".folderThumb{position:relative;height:135px;display:flex;align-items:center;justify-content:center;background:linear-gradient(135deg,#fffbeb,#fef3c7);border-radius:10px}")
                .append(".folderShape{width:66px;height:50px;position:relative;background:linear-gradient(135deg,#fbbf24,#f59e0b);border-radius:5px 5px 9px 9px;box-shadow:0 4px 10px rgba(245,158,11,.3)}")
                .append(".folderShape:before{content:'';position:absolute;top:-9px;left:0;width:30px;height:11px;background:linear-gradient(135deg,#fcd34d,#fbbf24);border-radius:6px 6px 0 0}")
                .append(".miniFolder{display:inline-block;width:15px;height:11px;background:#f59e0b;border-radius:2px 2px 3px 3px;position:relative;margin-right:7px;vertical-align:-1px}")
                .append(".miniFolder:before{content:'';position:absolute;top:-4px;left:0;width:7px;height:4px;background:#fbbf24;border-radius:2px 2px 0 0}")
                .append("#treeModal{display:none;position:fixed;inset:0;background:rgba(17,24,39,.45);z-index:25;")
                .append("align-items:center;justify-content:center;padding:16px}")
                .append("#lightbox{display:none;position:fixed;inset:0;background:rgba(0,0,0,.96);z-index:20;")
                .append("align-items:center;justify-content:center;flex-direction:column;touch-action:pan-y}")
                .append("#lightbox img{max-width:100%;max-height:78vh;object-fit:contain;-webkit-touch-callout:none;-webkit-user-select:none;user-select:none}")
                .append(".viewName{color:#fff;font-size:15px;font-weight:600;text-align:center;margin-top:10px;")
                .append("padding:0 16px;max-width:100%;overflow:hidden;text-overflow:ellipsis;white-space:nowrap}")
                .append(".nav{display:flex;gap:10px;justify-content:center;width:100%}")
                .append(".navMain{margin-top:14px}")
                .append(".navExtra{margin-top:9px;padding:0 12px;flex-wrap:wrap}")
                .append(".navMain button{flex:0 1 150px;font-size:16px;font-weight:600;padding:11px 10px}")
                .append(".nav button{background:rgba(255,255,255,.14);border-color:rgba(255,255,255,.25);color:#fff}")
                .append(".nav button:hover{background:rgba(255,255,255,.24);color:#fff;border-color:rgba(255,255,255,.4)}")
                .append(".viewStatus{min-height:18px;margin-top:10px;color:#cbd5e1;font-size:13px;text-align:center}")
                .append(".viewTags{display:flex;flex-wrap:wrap;gap:6px;justify-content:center;margin-top:7px;min-height:20px}")
                .append(".viewTags span{padding:3px 10px;border-radius:10px;background:rgba(255,255,255,.14);color:#fff;font-size:12px}")
                .append(".viewBack{position:absolute;top:14px;left:14px;z-index:2;display:flex;align-items:center;justify-content:center;")
                .append("width:38px;height:38px;padding:0;border-radius:10px;border:1px solid rgba(255,255,255,.3);")
                .append("background:rgba(255,255,255,.12);color:#fff;cursor:pointer}")
                .append(".viewBack svg{width:20px;height:20px;fill:none;stroke:currentColor;stroke-width:2;stroke-linecap:round;stroke-linejoin:round}")
                .append(".viewDelete{position:absolute;top:14px;right:14px;z-index:2;display:flex;align-items:center;gap:6px;")
                .append("padding:8px 12px;border-radius:10px;border:1px solid rgba(255,107,107,.5);")
                .append("background:rgba(30,30,30,.72);color:#ff7676;font-size:14px;font-weight:600;cursor:pointer}")
                .append(".viewDelete:hover{background:rgba(80,25,25,.85);border-color:#ff7676}")
                .append(".viewDelete svg{width:17px;height:17px;fill:none;stroke:currentColor;stroke-width:2;stroke-linecap:round;stroke-linejoin:round}")
                .append("#modal{display:none;position:fixed;inset:0;background:rgba(17,24,39,.45);z-index:30;")
                .append("align-items:center;justify-content:center;padding:16px}")
                .append(".modalBox{width:100%;max-width:460px;background:#fff;border-radius:16px;padding:20px;")
                .append("max-height:86vh;overflow:auto;box-shadow:0 20px 60px rgba(0,0,0,.25)}")
                .append(".modalBox h2{font-size:18px;margin:0 0 14px;color:#111827}")
                .append(".mLabel{font-size:13px;color:#6b7280;margin:14px 0 6px;font-weight:500}")
                .append(".tagRow{display:flex;align-items:center;gap:9px;padding:8px 0;font-size:14px;cursor:pointer}")
                .append(".tagChk{width:17px;height:17px;flex:none;margin:0;accent-color:#4f46e5;cursor:pointer}")
                .append(".modalActions{display:flex;justify-content:flex-end;gap:8px;margin-top:18px}")
                .append("</style></head><body oncontextmenu=\"return false\" onclick=\"hideTagSuggest()\"><div class=\"wrap\">")
                .append("<div class=\"pageHead\"><a class=\"backIcon\" href=\"/\" title=\"返回功能选择\" aria-label=\"返回功能选择\">")
                .append("<svg viewBox=\"0 0 24 24\" aria-hidden=\"true\"><path d=\"M19 12H5\"/><path d=\"M12 19l-7-7 7-7\"/></svg>")
                .append("</a><h1>图片管理</h1></div>")
                .append("<div class=\"card\"><div class=\"crumbBar\" id=\"crumb\"></div>")
                .append("<div class=\"row\"><button onclick=\"showTree()\">文件夹 ▾</button>")
                .append("<button onclick=\"parentFolder()\">上级</button>")
                .append("<button onclick=\"loadImages()\">刷新</button>")
                .append("<button id=\"multiBtn\" onclick=\"toggleSelectMode()\">多选</button></div>")
                .append("<div class=\"row\"><div class=\"tagSearchWrap\">")
                .append("<input id=\"tag\" type=\"text\" placeholder=\"标签关键字（点击列出已有标签）\" ")
                .append("onclick=\"event.stopPropagation();showTagSuggest()\" oninput=\"showTagSuggest(true)\">")
                .append("<div class=\"tagSuggest\" id=\"tagSuggest\"></div></div>")
                .append("<button onclick=\"searchTag()\">搜索标签</button>")
                .append("<button onclick=\"clearSearch()\">全部</button></div>")
                .append("<div class=\"row\"><button onclick=\"newFolder()\">新建文件夹</button>")
                .append("<button id=\"delFolder\" class=\"danger\" onclick=\"deleteFolder()\">删除文件夹</button>")
                .append("<span class=\"hint\" id=\"count\"></span></div></div>")
                .append("<div class=\"card\" id=\"bulkBar\" style=\"display:none\"><div class=\"row\" id=\"bulkBtns\"></div>")
                .append("<div class=\"hint\" id=\"selectedInfo\"></div></div>")
                .append("<div class=\"grid\" id=\"grid\"></div>")
                .append("<div class=\"empty\" id=\"empty\" style=\"display:none\">这里还没有图片</div>")
                .append("</div>")
                .append("<div id=\"lightbox\">")
                .append("<button class=\"viewBack\" onclick=\"closeView()\" title=\"返回图片列表\" aria-label=\"返回图片列表\">")
                .append("<svg viewBox=\"0 0 24 24\" aria-hidden=\"true\"><path d=\"M19 12H5\"/><path d=\"M12 19l-7-7 7-7\"/></svg></button>")
                .append("<button class=\"viewDelete\" onclick=\"deletePaths([state.images[state.viewIndex].path])\">")
                .append("<svg viewBox=\"0 0 24 24\" aria-hidden=\"true\"><path d=\"M4 7h16M10 11v6M14 11v6M6 7l1 13h10l1-13M9 7V4h6v3\"/></svg>删除</button>")
                .append("<img id=\"full\"><div class=\"viewName\" id=\"viewName\"></div>")
                .append("<div class=\"viewTags\" id=\"viewTags\"></div>")
                .append("<div class=\"nav navMain\">")
                .append("<button onclick=\"viewStep(-1)\">‹ 上一张</button>")
                .append("<button onclick=\"viewStep(1)\">下一张 ›</button></div>")
                .append("<div class=\"nav navExtra\">")
                .append("<button onclick=\"viewOriginal()\">查看原图</button>")
                .append("<button onclick=\"renameCurrent()\">重命名</button>")
                .append("<button onclick=\"movePaths([state.images[state.viewIndex].path])\">移动</button>")
                .append("<button onclick=\"tagPaths([state.images[state.viewIndex].path])\">标签</button></div>")
                .append("<div class=\"viewStatus\" id=\"viewStatus\"></div></div>")
                .append("<div id=\"modal\"><div class=\"modalBox\"><h2 id=\"modalTitle\"></h2>")
                .append("<div id=\"modalBody\"></div><div class=\"modalActions\">")
                .append("<button onclick=\"closeModal()\">取消</button>")
                .append("<button id=\"modalOk\" class=\"primary\">确定</button></div></div></div>")
                .append("<div id=\"treeModal\"><div class=\"modalBox\"><h2>选择文件夹</h2>")
                .append("<div id=\"treeBody\"></div><div class=\"modalActions\">")
                .append("<button onclick=\"$('treeModal').style.display='none'\">关闭</button></div></div></div>")
                .append("<script>")
                .append("var state={folder:'',tag:'',images:[],subFolders:[],selected:{},selFolders:{},selecting:false,viewIndex:-1,foldersReady:false};")
                .append("var pressTimer=null,pressX=0,pressY=0,pressActive=false,suppressClick=false;")
                .append("var isTouch=('ontouchstart' in window)||navigator.maxTouchPoints>0;")
                .append("function $(id){return document.getElementById(id)}")
                .append("function esc(s){var d=document.createElement('div');d.textContent=s==null?'':s;return d.innerHTML}")
                .append("function formOf(data){var p=new URLSearchParams();for(var k in data){var v=data[k];if(v==null)continue;if(Array.isArray(v)){v.forEach(function(x){p.append(k,x)})}else p.append(k,v)}return p}")
                .append("function get(url,cb){fetch(url).then(function(r){return r.json()}).then(cb).catch(function(e){alert('请求失败：'+e)})}")
                .append("function send(url,data,cb){fetch(url,{method:'POST',body:formOf(data)}).then(function(r){return r.json()}).then(function(d){if(d.ok){cb(d)}else{alert(d.message||'操作失败')}}).catch(function(e){alert('请求失败：'+e)})}")
                .append("function renderCrumb(){var parts=state.folder?state.folder.split('/'):[];var html='<button class=\"crumb'+(state.folder?'':' cur')+'\" onclick=\"gotoFolder(\\'\\')\"><span class=\"miniFolder\"></span>全部图片</button>';var acc='';parts.forEach(function(p,i){acc=acc?acc+'/'+p:p;var last=i===parts.length-1;html+='<span class=\"sep\">›</span>';html+='<button class=\"crumb'+(last?' cur':'')+'\" onclick=\"gotoFolder(\\''+acc.replace(/'/g,\"\\\\'\")+'\\')\"><span class=\"miniFolder\"></span>'+esc(p)+'</button>'});$('crumb').innerHTML=html}")
                .append("function folderPath(i){return state.folder?state.folder+'/'+state.subFolders[i]:state.subFolders[i]}")
                .append("function gotoFolder(f){state.folder=f||'';state.tag='';$('tag').value='';exitSelect();$('delFolder').disabled=!state.folder;renderCrumb();loadImages()}")
                .append("function parentFolder(){var i=state.folder.lastIndexOf('/');gotoFolder(i<0?'':state.folder.substring(0,i))}")
                .append("function showTree(){get('/api/folders',function(d){var parts=(d.all||[]).map(function(p){return p.split('/')});var roots=[];parts.forEach(function(a){if(roots.indexOf(a[0])<0)roots.push(a[0])});var out='<div class=\"treeRow\" onclick=\"gotoFolder(\\'\\')\"><span class=\"miniFolder\"></span>全部图片</div>';roots.sort().forEach(function(r){out+=treeNode(r,1,parts)});$('treeBody').innerHTML=out;$('treeModal').style.display='flex'})}")
                .append("function treeNode(name,depth,parts,prefix){prefix=prefix||name;var out='<div class=\"treeRow\" style=\"padding-left:'+(depth*14+8)+'px\" onclick=\"gotoFolder(\\''+prefix.replace(/'/g,\"\\\\'\")+'\\')\"><span class=\"miniFolder\"></span>'+esc(name)+'</div>';var seen={};parts.forEach(function(a){if(a.length>depth&&a[depth-1]===name){var child=a[depth];if(!seen[child]){seen[child]=true;out+=treeNode(child,depth+1,parts,prefix+'/'+child)}}});return out}")
                .append("function loadFolders(cb){get('/api/folders',function(d){if(!state.foldersReady){state.folder=d.defaultFolder||'';state.foldersReady=true}$('delFolder').disabled=!state.folder;renderCrumb();if(cb)cb()})}")
                .append("function loadImages(){var u='/api/images?folder='+encodeURIComponent(state.folder)+'&tag='+encodeURIComponent(state.tag);get(u,function(d){state.images=d.images||[];state.selected={};get('/api/folders?parent='+encodeURIComponent(state.folder),function(fd){state.subFolders=fd.children||[];state.selFolders={};state.selecting=false;document.body.classList.remove('selecting');renderBulk();render()})})}")
                .append("function hideTagSuggest(){$('tagSuggest').style.display='none'}")
                .append("function showTagSuggest(force){var sb=$('tagSuggest');if(!force&&sb.style.display==='block'){sb.style.display='none';return}var q=($('tag').value||'').trim();get('/api/tags',function(d){var tags=(d.tags||[]).filter(function(t){return !q||t.indexOf(q)>=0});var box=$('tagSuggest');if(!tags.length){box.innerHTML='<div class=\"tagSuggestEmpty\">'+(q?'没有匹配的标签':'还没有标签')+'</div>';box.style.display='block';return}var html='';tags.forEach(function(t){html+='<div class=\"tagSuggestItem\" data-t=\"'+esc(t)+'\" onclick=\"event.stopPropagation();pickTagSuggest(this.getAttribute(\\'data-t\\'))\">'+esc(t)+'</div>'});box.innerHTML=html;box.style.display='block'})}")
                .append("function pickTagSuggest(t){$('tag').value=t;hideTagSuggest();searchTag()}")
                .append("function searchTag(){hideTagSuggest();state.tag=$('tag').value.trim();loadImages()}")
                .append("function clearSearch(){$('tag').value='';state.tag='';hideTagSuggest();loadImages()}")
                .append("function pressStart(e,type,idx){if(!isTouch)return;if(e.button!=null&&e.button!==0)return;pressX=e.clientX||0;pressY=e.clientY||0;pressActive=true;suppressClick=false;clearTimeout(pressTimer);pressTimer=setTimeout(function(){if(!pressActive)return;suppressClick=true;enterSelect(type,idx);if(navigator.vibrate)navigator.vibrate(20)},500)}")
                .append("function pressMove(e){if(!pressActive)return;if(Math.abs((e.clientX||0)-pressX)>10||Math.abs((e.clientY||0)-pressY)>10){clearTimeout(pressTimer);pressActive=false}}")
                .append("function pressEnd(){pressActive=false;clearTimeout(pressTimer);pressTimer=null}")
                .append("function enterSelect(type,idx){state.selecting=true;document.body.classList.add('selecting');toggleSelect(type,idx,true)}")
                .append("function exitSelect(){state.selecting=false;state.selected={};state.selFolders={};suppressClick=false;document.body.classList.remove('selecting');renderBulk();updateChecks()}")
                .append("function toggleSelect(type,idx,force){if(!state.selecting){state.selecting=true;document.body.classList.add('selecting')}var on=force===true;if(type==='image'){var p=state.images[idx].path;if(on||!state.selected[p])state.selected[p]=true;else delete state.selected[p]}else{var f=folderPath(idx);if(on||!state.selFolders[f])state.selFolders[f]=true;else delete state.selFolders[f]}renderBulk();updateChecks()}")
                .append("function updateChecks(){var a=document.querySelectorAll('.imgPick');for(var i=0;i<a.length;i++){var im=state.images[i];a[i].checked=!!(im&&state.selected[im.path])}var b=document.querySelectorAll('.folderPick');for(var j=0;j<b.length;j++){b[j].checked=!!state.selFolders[folderPath(j)]}}")
                .append("function selectedPaths(){return Object.keys(state.selected)}")
                .append("function selFolderPaths(){return Object.keys(state.selFolders)}")
                .append("function allCount(){return selectedPaths().length+selFolderPaths().length}")
                .append("function selectAll(){var n=allCount(),total=state.images.length+(state.tag?0:state.subFolders.length);state.selected={};state.selFolders={};if(n!==total){state.images.forEach(function(im){state.selected[im.path]=true});if(!state.tag)state.subFolders.forEach(function(_,i){state.selFolders[folderPath(i)]=true})}renderBulk();updateChecks()}")
                .append("function renderBulk(){var bar=$('bulkBar'),btns=$('bulkBtns');if(!state.selecting){bar.style.display='none';return}bar.style.display='block';var ni=selectedPaths().length,nf=selFolderPaths().length,d=allCount()?'':' disabled';var html='<button onclick=\"selectAll()\">全选 / 取消</button>';html+='<button onclick=\"moveSelection()\"'+d+'>移动</button>';html+='<button class=\"danger\" onclick=\"deleteSelection()\"'+d+'>删除</button>';if(ni>0&&nf===0)html+='<button onclick=\"tagPaths(selectedPaths())\">批量标签</button>';btns.innerHTML=html+'<button onclick=\"exitSelect()\">退出选择</button>';$('selectedInfo').textContent='已选 '+ni+' 张图片、'+nf+' 个文件夹'+(isTouch?'（长按可多选）':'（点击复选框多选）')}")
                .append("function render(){var g=$('grid');$('count').textContent='文件夹 '+state.subFolders.length+' 个 · 图片 '+state.images.length+' 张';$('empty').style.display=(state.subFolders.length+state.images.length)?'none':'block';var html='';if(!state.tag){state.subFolders.forEach(function(name,i){html+='<div class=\"cell folderCell'+(state.selFolders[folderPath(i)]?' selected':'')+'\" onpointerdown=\"pressStart(event,\\'folder\\','+i+')\" onpointermove=\"pressMove(event)\" onpointerup=\"pressEnd()\" onpointercancel=\"pressEnd()\" onclick=\"cellClick(\\'folder\\','+i+')\"><div class=\"cardMoreWrap\"><button class=\"cardMore\" title=\"更多\" onclick=\"event.stopPropagation();toggleCardMenu(event,'+i+')\">⋯</button><div class=\"cardMenu\"><button onclick=\"event.stopPropagation();closeCardMenus();promptRenameFolder(cardMenuFolder)\">重命名</button><button class=\"danger\" onclick=\"event.stopPropagation();closeCardMenus();deleteFolder(cardMenuFolder)\">删除</button></div></div><div class=\"folderThumb\"><div class=\"folderShape\"></div><input class=\"pick folderPick\" type=\"checkbox\" onclick=\"event.stopPropagation();toggleSelect(\\'folder\\','+i+')\"></div><div class=\"name\" title=\"'+esc(name)+'\">'+esc(name)+'</div></div>'})}html+=state.images.map(function(im,i){var tags=(im.tags||[]).map(function(t){return '<span class=\"tag\">'+esc(t)+'</span>'}).join('');return '<div class=\"cell'+(state.selected[im.path]?' selected':'')+'\" onpointerdown=\"pressStart(event,\\'image\\','+i+')\" onpointermove=\"pressMove(event)\" onpointerup=\"pressEnd()\" onpointercancel=\"pressEnd()\" onclick=\"cellClick(\\'image\\','+i+')\"><div class=\"thumbWrap\"><img src=\"/image?path='+encodeURIComponent(im.path)+'&size=260\" draggable=\"false\"><input class=\"pick imgPick\" type=\"checkbox\" onclick=\"event.stopPropagation();toggleSelect(\\'image\\','+i+')\"></div><div class=\"name\" title=\"'+esc(im.name)+'\">'+esc(im.name)+'</div><div class=\"tags\">'+tags+'</div></div>'}).join('');g.innerHTML=html;updateChecks()}")
                .append("function cellClick(type,idx){closeCardMenus();if(suppressClick){suppressClick=false;return}if(state.selecting){toggleSelect(type,idx);return}if(type==='folder')gotoFolder(folderPath(idx));else view(idx)}")
                .append("function openModal(title,body,okText,onOk){$('modalTitle').textContent=title;$('modalBody').innerHTML=body;$('modalOk').textContent=okText;$('modalOk').onclick=function(){if(onOk()!==false)closeModal()};$('modal').style.display='flex'}")
                .append("function closeModal(){$('modal').style.display='none'}")
                .append("function newFolder(){openModal('新建文件夹','<p class=\"hint\">当前位置：'+(state.folder||'根目录')+'</p><input id=\"folderName\" type=\"text\" placeholder=\"输入名称，可含 / 建多层\" style=\"width:100%\">','创建',function(){var n=$('folderName').value.trim();if(!n){alert('请输入名称');return false}send('/folder/create',{parent:state.folder,name:n},function(d){closeModal();state.folder=d.path||state.folder;loadFolders(function(){loadImages()})});return false})}")
                .append("function deleteFolder(f){f=f||state.folder;if(!f){alert('根目录不能删除');return}openModal('删除文件夹','<p>确定删除文件夹「'+esc(f)+'」吗？其中所有图片和子文件夹都会被删除，此操作不可恢复。</p>','确认删除',function(){send('/folder/delete',{folder:f},function(r){closeModal();alert('已删除文件夹，共 '+r.deleted+' 张图片');state.folder='';loadFolders(function(){loadImages()})});return false})}")
                .append("var cardMenuFolder='';")
                .append("function closeCardMenus(){var a=document.querySelectorAll('.cardMenu');for(var i=0;i<a.length;i++)a[i].style.display='none'}")
                .append("function toggleCardMenu(e,i){e.stopPropagation();var wrap=e.currentTarget.parentNode;var menu=wrap.querySelector('.cardMenu');var open=menu.style.display==='block';closeCardMenus();if(!open){cardMenuFolder=folderPath(i);menu.style.display='block'}}")
                .append("function toggleSelectMode(){closeCardMenus();if(state.selecting)exitSelect();else{state.selecting=true;document.body.classList.add('selecting');renderBulk();updateChecks()}}")
                .append("function promptRenameFolder(f){var parts=f.split('/');var old=parts[parts.length-1];openModal('重命名文件夹','<p class=\"hint\">原名称：'+esc(old)+'</p><input id=\"renameInput\" type=\"text\" value=\"'+esc(old)+'\" style=\"width:100%\">','保存',function(){var n=$('renameInput').value.trim();if(!n){alert('请输入新名称');return false}if(n===old){closeModal();return false}send('/folder/rename',{folder:f,name:n},function(d){closeModal();loadImages()});return false})}")
                .append("function moveFolderTreeHtml(all,exclude,current){var usable=(all||[]).filter(function(f){return !exclude.some(function(s){return f===s||f.indexOf(s+'/')===0})});var parts=usable.map(function(p){return p.split('/')});var roots=[];parts.forEach(function(a){if(roots.indexOf(a[0])<0)roots.push(a[0])});var html='<div class=\"treeRow'+(current?'':' cur')+'\" data-f=\"\" onclick=\"pickMoveFolder(this)\"><span class=\"miniFolder\"></span>全部图片（根目录）</div>';roots.sort().forEach(function(r){html+=moveTreeNode(r,1,parts,current)});return html}")
                .append("function moveTreeNode(name,depth,parts,current,prefix){prefix=prefix||name;var out='<div class=\"treeRow'+(prefix===current?' cur':'')+'\" data-f=\"'+esc(prefix)+'\" style=\"padding-left:'+(depth*14+8)+'px\" onclick=\"pickMoveFolder(this)\"><span class=\"miniFolder\"></span>'+esc(name)+'</div>';var seen={};parts.forEach(function(a){if(a.length>depth&&a[depth-1]===name){var child=a[depth];if(!seen[child]){seen[child]=true;out+=moveTreeNode(child,depth+1,parts,current,prefix+'/'+child)}}});return out}")
                .append("function pickMoveFolder(el){var f=el.getAttribute('data-f')||'';$('moveFolder').value=f;$('moveFolderLabel').textContent=f||'（根目录）';var rows=$('moveTree').querySelectorAll('.treeRow');for(var i=0;i<rows.length;i++)rows[i].className='treeRow'+(rows[i]===el?' cur':'')}")
                .append("function toggleMoveTree(){var t=$('moveTree');t.style.display=t.style.display==='block'?'none':'block'}")
                .append("function openMoveDialog(paths,folders){get('/api/folders',function(d){var body='<div class=\"mLabel\">目标文件夹</div><button type=\"button\" class=\"picker\" id=\"moveFolderBtn\" onclick=\"toggleMoveTree()\"><span class=\"miniFolder\"></span><span id=\"moveFolderLabel\">（根目录）</span></button><div id=\"moveTree\"></div><div class=\"mLabel\">或输入新文件夹路径（可建多层）</div><input id=\"moveNew\" type=\"text\" placeholder=\"输入新文件夹路径\" style=\"width:100%\"><input type=\"hidden\" id=\"moveFolder\" value=\"\">';openModal(folders&&folders.length?'移动':'移动图片',body,'移动',function(){var target=$('moveNew').value.trim()||$('moveFolder').value;var jobs=[];if(paths.length){var pd={paths:paths};if(target)pd.folder=target;jobs.push(fetch('/image/move',{method:'POST',body:formOf(pd)}))}if(folders.length){var fd={folders:folders};if(target)fd.parent=target;jobs.push(fetch('/folder/move',{method:'POST',body:formOf(fd)}))}Promise.all(jobs).then(function(){closeModal();alert('已移动 '+(paths.length+folders.length)+' 项');if(folders.length)loadFolders(function(){exitSelect();loadImages()});else{exitSelect();loadImages()}}).catch(function(e){alert('移动失败：'+e)});return false});$('moveTree').innerHTML=moveFolderTreeHtml(d.all,folders||[],'')})}")
                .append("function moveSelection(){var paths=selectedPaths(),folders=selFolderPaths();if(!paths.length&&!folders.length)return;openMoveDialog(paths,folders)}")
                .append("function deleteSelection(){var paths=selectedPaths(),folders=selFolderPaths();if(!paths.length&&!folders.length)return;var desc=(paths.length?paths.length+' 张图片':'')+(paths.length&&folders.length?'、':'')+(folders.length?folders.length+' 个文件夹':'');openModal('删除','<p>确定删除选中的 '+desc+' 吗？文件夹中的图片和子文件夹都会被删除，此操作不可恢复。</p>','确认删除',function(){var jobs=[];if(paths.length)jobs.push(fetch('/image/delete',{method:'POST',body:formOf({paths:paths})}));if(folders.length)jobs.push(fetch('/folder/delete',{method:'POST',body:formOf({folders:folders})}));Promise.all(jobs).then(function(){closeModal();alert('已删除 '+desc);exitSelect();loadFolders(function(){loadImages()})}).catch(function(e){alert('删除失败：'+e)});return false})}")
                .append("function imageUrl(p,size){return '/image?path='+encodeURIComponent(p)+(size?('&size='+size):'')}")
                .append("function view(i){if(i<0||i>=state.images.length)return;state.viewIndex=i;var p=state.images[i].path;$('viewName').textContent=state.images[i].name;$('viewTags').innerHTML=(state.images[i].tags||[]).map(function(t){return '<span>'+esc(t)+'</span>'}).join('');$('full').src=imageUrl(p,320);$('viewStatus').textContent='正在加载清晰图…';$('lightbox').style.display='flex';var hi=new Image();hi.onload=function(){if(state.viewIndex===i){$('full').src=imageUrl(p,1600);$('viewStatus').textContent=''}};hi.src=imageUrl(p,1600);preload(i+1);preload(i-1)}")
                .append("function preload(i){if(i<0||i>=state.images.length)return;var im=new Image();im.src=imageUrl(state.images[i].path,1600)}")
                .append("function viewOriginal(){if(state.viewIndex<0)return;var p=state.images[state.viewIndex].path;$('viewStatus').textContent='加载原图中…';var im=new Image();im.onload=function(){$('full').src=im.src;$('viewStatus').textContent=''};im.src=imageUrl(p,0)}")
                .append("function viewStep(n){if(!state.images.length)return;view((state.viewIndex+n+state.images.length)%state.images.length)}")
                .append("function closeView(){$('lightbox').style.display='none';$('full').src='';$('viewStatus').textContent='';$('viewTags').innerHTML=''}")
                .append("function renameCurrent(){if(state.viewIndex<0)return;var im=state.images[state.viewIndex];var dot=im.name.lastIndexOf('.');var base=dot>0?im.name.substring(0,dot):im.name;openModal('重命名图片','<p class=\"hint\">原名称：'+esc(im.name)+'</p><input id=\"renameInput\" type=\"text\" value=\"'+esc(base)+'\" style=\"width:100%\"><p class=\"hint\">不需输入扩展名，会自动保留</p>','保存',function(){var n=$('renameInput').value.trim();if(!n){alert('请输入新名称');return false}send('/image/rename',{path:im.path,name:n},function(d){closeModal();loadImages()});return false})}")
                .append("function movePaths(paths){if(!paths.length)return;openMoveDialog(paths,[])}")
                .append("function deletePaths(paths){if(!paths.length)return;openModal('删除图片','<p>确定删除选中的 '+paths.length+' 张图片吗？此操作不可恢复。</p>','确认删除',function(){send('/image/delete',{paths:paths},function(r){closeModal();alert('已删除 '+r.done+' 张');closeView();loadImages()});return false})}")
                .append("function tagPaths(paths){if(!paths.length)return;var common=null;paths.forEach(function(p){var arr=[];state.images.forEach(function(im){if(im.path===p)arr=im.tags||[]});if(common===null)common=arr.slice();else common=common.filter(function(t){return arr.indexOf(t)>=0})});if(common===null)common=[];get('/api/tags',function(d){var tags=d.tags||[];var body='<div class=\"mLabel\">勾选标签</div>';if(tags.length){tags.forEach(function(t){body+='<label class=\"tagRow\"><input type=\"checkbox\" class=\"tagChk\" value=\"'+esc(t)+'\"'+(common.indexOf(t)>=0?' checked':'')+'><span>'+esc(t)+'</span></label>'})}else body+='<p class=\"hint\">还没有标签，可以直接新建</p>';body+='<div class=\"mLabel\">新建标签</div><input id=\"newTag\" type=\"text\" placeholder=\"输入标签名称\" style=\"width:100%\">';openModal('管理标签',body,'保存',function(){var adds=[],removes=[];var checks=document.querySelectorAll('.tagChk');for(var i=0;i<checks.length;i++){var t=checks[i].value;if(checks[i].checked&&common.indexOf(t)<0)adds.push(t);if(!checks[i].checked&&common.indexOf(t)>=0)removes.push(t)}var nt=$('newTag').value.trim();if(nt)adds.push(nt);var jobs=[];if(adds.length)jobs.push(fetch('/tag/add',{method:'POST',body:formOf({paths:paths,tag:adds})}));if(removes.length)jobs.push(fetch('/tag/remove',{method:'POST',body:formOf({paths:paths,tag:removes})}));if(jobs.length){Promise.all(jobs).then(function(){closeModal();loadImages()}).catch(function(e){alert('保存失败：'+e)})}else closeModal();return false})})}")
                .append("var svX=0,svY=0,svEdge=false;")
                .append("(function(){var lb=$('lightbox');")
                .append("lb.addEventListener('touchstart',function(e){if(e.touches.length!==1)return;var t=e.touches[0];svX=t.clientX;svY=t.clientY;svEdge=(svX<=44||svX>=window.innerWidth-44)},{passive:true});")
                .append("lb.addEventListener('touchmove',function(e){if(svEdge&&e.touches.length===1){var t=e.touches[0];var dx=Math.abs(t.clientX-svX);if(dx>10&&dx>Math.abs(t.clientY-svY))e.preventDefault()}},{passive:false});")
                .append("lb.addEventListener('touchend',function(e){if($('lightbox').style.display!=='flex')return;var t=e.changedTouches[0];var dx=t.clientX-svX,dy=t.clientY-svY;if(Math.abs(dx)>60&&Math.abs(dx)>Math.abs(dy)*1.2){if(svEdge)closeView();else viewStep(dx<0?1:-1)}svEdge=false},{passive:true});")
                .append("})();")
                .append("loadFolders(function(){loadImages()});")
                .append("</script></body></html>");
        return h.toString();
    }

    static String todo(String query) {
        int active = 0;
        if (query != null) {
            for (String pair : query.split("&")) {
                if (pair.startsWith("tab=")) {
                    try {
                        active = Integer.parseInt(pair.substring(4));
                    } catch (Exception ignored) {
                    }
                }
            }
        }
        if (active < 0 || active > 2) {
            active = 0;
        }
        final int selected = active;

        StringBuilder html = new StringBuilder();
        html.append("<!doctype html><html lang=\"zh-CN\"><head><meta charset=\"utf-8\">")
                .append("<meta name=\"viewport\" content=\"width=device-width,initial-scale=1\">")
                .append("<title>待办事项 · Kindle助手</title><style>")
                .append("*{box-sizing:border-box}body{margin:0;min-height:100vh;background:#eef1f4;")
                .append("color:#1a1a1a;font-family:system-ui,-apple-system,'Segoe UI',sans-serif;")
                .append("display:flex;align-items:flex-start;justify-content:center;padding:8px 14px}")
                .append(".wrap{width:100%;max-width:680px}h1{font-size:23px;margin:0 0 16px}")
                .append(".card{background:#fff;border-radius:14px;padding:18px;margin-bottom:16px;")
                .append("box-shadow:0 6px 22px rgba(0,0,0,.06)}")
                .append(".add{display:flex;gap:8px;margin-bottom:18px}")
                .append("input[type=text]{flex:1;min-width:0;padding:12px;border:1px solid #b8bec6;")
                .append("border-radius:8px;font-size:16px}")
                .append("button{padding:9px 12px;border:1px solid #111;border-radius:8px;background:#fff;")
                .append("color:#111;font-size:14px;font-weight:600;cursor:pointer;white-space:nowrap}")
                .append("button.primary{background:#111;color:#fff}")
                .append("button.danger{border-color:#b3261e;color:#b3261e}")
                .append(".row{padding:10px 0;border-bottom:1px solid #e5e7eb}")
                .append(".row-top{display:flex;align-items:center;gap:8px;flex-wrap:wrap}")
                .append(".row .title{flex:1;min-width:140px;font-size:16px;word-break:break-all}")
                .append(".row .time{display:block;margin-top:6px;font-size:12px;color:#6b7280}")
                .append(".row.done .title{text-decoration:line-through;color:#6b7280}")
                .append(".row .top-form{display:inline-flex}")
                .append(".row .more{min-width:38px;padding:8px 10px;font-size:18px;line-height:1}")
                .append(".row-menu{display:none;margin-top:10px;padding:10px;border:1px solid #d1d5db;")
                .append("border-radius:10px;background:#f9fafb;gap:8px;align-items:center;flex-wrap:wrap}")
                .append(".row-menu.show{display:flex}")
                .append(".row-menu form{display:inline-flex;gap:6px}")
                .append(".row-menu input[type=text]{flex:1;min-width:160px;padding:8px;font-size:14px}")
                .append(".row-menu button{padding:8px 10px;font-size:13px}")
                .append(".empty{color:#6b7280;font-size:14px;padding:6px 0}")
                .append(".pageHead{position:relative;display:flex;align-items:center;justify-content:center;min-height:46px;margin:0 0 16px}")
                .append(".pageHead h1{font-family:inherit;font-size:18px;font-weight:600;color:#111827;margin:0;text-align:center}")
                .append(".backIcon{position:absolute;left:0;top:50%;transform:translateY(-50%);width:36px;height:36px;")
                .append("display:flex;align-items:center;justify-content:center;border:1px solid #e5e7eb;border-radius:10px;")
                .append("background:#fff;color:#374151;text-decoration:none;box-shadow:0 1px 3px rgba(17,24,39,.05)}")
                .append(".backIcon:hover{background:#f5f6ff;color:#4f46e5;border-color:#c7d2fe}")
                .append(".backIcon svg{width:20px;height:20px;fill:none;stroke:currentColor;stroke-width:2;stroke-linecap:round;stroke-linejoin:round}")
                .append(".tabs{display:flex;gap:8px;margin-bottom:16px}")
                .append(".tabs button{flex:1;padding:12px 4px;font-size:15px}")
                .append(".tabs button.active{background:#111;color:#fff}")
                .append(".section{display:none}.section.show{display:block}")
                .append("</style></head><body><div class=\"wrap\">")
                .append("<div class=\"pageHead\"><a class=\"backIcon\" href=\"/\" title=\"返回功能选择\" aria-label=\"返回功能选择\">")
                .append("<svg viewBox=\"0 0 24 24\" aria-hidden=\"true\"><path d=\"M19 12H5\"/><path d=\"M12 19l-7-7 7-7\"/></svg>")
                .append("</a><h1>待办事项</h1></div>")
                .append("<div class=\"tabs\">")
                .append(tabButton(0, "未完成", selected))
                .append(tabButton(1, "已完成", selected))
                .append(tabButton(2, "已删除", selected))
                .append("</div>")
                .append("<form class=\"add\" method=\"post\" action=\"/todo/add\">")
                .append(hiddenTab(selected))
                .append("<input type=\"text\" name=\"title\" placeholder=\"输入新的待办事项\" required>")
                .append("<button class=\"primary\" type=\"submit\">添加</button></form>");

        appendSection(html, TodoStore.PENDING, "未完成", selected);
        appendSection(html, TodoStore.DONE, "已完成", selected);
        appendSection(html, TodoStore.DELETED, "已删除", selected);

        html.append("<script>function showTab(i,btn){"
                + "var s=document.querySelectorAll('.section'),b=document.querySelectorAll('.tabs button');"
                + "for(var j=0;j<s.length;j++)s[j].className='section'+(j===i?' show':'');"
                + "for(var j=0;j<b.length;j++)b[j].className=j===i?'active':'';"
                + "}function toggleMenu(btn){"
                + "var menu=btn.parentNode.parentNode.querySelector('.row-menu');"
                + "if(menu){var open=menu.classList.toggle('show');"
                + "btn.setAttribute('aria-expanded',open?'true':'false');}"
                + "}</script></div></body></html>");
        return html.toString();
    }

    private static void appendSection(StringBuilder html, int status, String name, int selected) {
        List<TodoStore.Todo> items = TodoStore.list(status);
        html.append("<div class=\"section")
                .append(status == selected ? " show" : "")
                .append("\"><div class=\"card\">");
        if (items.isEmpty()) {
            html.append("<div class=\"empty\">暂无事项</div>");
        }
        for (TodoStore.Todo todo : items) {
            html.append("<div class=\"row");
            if (status == TodoStore.DONE) {
                html.append(" done");
            }
            html.append("\"><div class=\"row-top\"><span class=\"title\">")
                    .append(escapeHtml(todo.title))
                    .append("</span>");

            if (status != TodoStore.PENDING) {
                html.append("<form class=\"top-form\" method=\"post\" action=\"/todo/status\">")
                        .append(hidden(todo.id)).append(hiddenStatus(TodoStore.PENDING))
                        .append(hiddenTab(selected))
                        .append("<button type=\"submit\">恢复</button></form>");
            } else {
                html.append("<form class=\"top-form\" method=\"post\" action=\"/todo/status\">")
                        .append(hidden(todo.id)).append(hiddenStatus(TodoStore.DONE))
                        .append(hiddenTab(selected))
                        .append("<button type=\"submit\">完成</button></form>");
            }

            html.append("<button class=\"more\" type=\"button\" title=\"更多操作\" ")
                    .append("aria-label=\"更多操作\" aria-expanded=\"false\" ")
                    .append("onclick=\"toggleMenu(this)\">⋯</button>")
                    .append("</div><span class=\"time\">")
                    .append(TodoStore.timeText(todo))
                    .append("</span><div class=\"row-menu\">");

            html.append("<form method=\"post\" action=\"/todo/update\">")
                    .append(hidden(todo.id)).append(hiddenTab(selected))
                    .append("<input type=\"text\" name=\"title\" value=\"")
                    .append(escapeHtml(todo.title)).append("\" required>")
                    .append("<button type=\"submit\">保存修改</button></form>");

            html.append("<form method=\"post\" action=\"/todo/delete\" ")
                    .append("onsubmit=\"return confirm('确定删除这条待办？')\">")
                    .append(hidden(todo.id)).append(hiddenTab(selected));
            if (status == TodoStore.DELETED) {
                html.append("<input type=\"hidden\" name=\"permanent\" value=\"1\">");
            }
            html.append("<button class=\"danger\" type=\"submit\">")
                    .append(status == TodoStore.DELETED ? "彻底删除" : "删除")
                    .append("</button></form></div></div>");
        }
        html.append("</div></div>");
    }

    private static String tabButton(int status, String name, int selected) {
        int count = TodoStore.list(status).size();
        return "<button type=\"button\" class=\"" + (status == selected ? "active" : "")
                + "\" onclick=\"showTab(" + status + ",this)\">" + name
                + " (" + count + ")</button>";
    }

    private static String hiddenTab(int status) {
        return "<input type=\"hidden\" name=\"tab\" value=\"" + status + "\">";
    }

    private static String hidden(long id) {
        return "<input type=\"hidden\" name=\"id\" value=\"" + id + "\">";
    }

    private static String hiddenStatus(int status) {
        return "<input type=\"hidden\" name=\"status\" value=\"" + status + "\">";
    }

    static String escapeHtml(String value) {
        if (value == null) {
            return "";
        }
        return value.replace("&", "&amp;").replace("<", "&lt;")
                .replace(">", "&gt;").replace("\"", "&quot;").replace("'", "&#39;");
    }
}
