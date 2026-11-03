/* 聊天页交互：发消息 → 先落库拿到 messageId → 再开 SSE 流接字。 */
(function () {
    var CTX = window.CTX || '';
    var sessionId = window.SESSION_ID || 0;
    var msgList = document.getElementById('msgList');
    var input = document.getElementById('input');
    var sendBtn = document.getElementById('sendBtn');
    var handoffBtn = document.getElementById('handoffBtn');
    var newBtn = document.getElementById('newBtn');

    var streaming = false;
    var handoffDone = false;

    function post(url, body) {
        return fetch(CTX + url, {
            method: 'POST',
            headers: {'Content-Type': 'application/json;charset=UTF-8'},
            body: JSON.stringify(body || {})
        }).then(function (r) {
            return r.json();
        });
    }

    function scrollBottom() {
        msgList.scrollTop = msgList.scrollHeight;
    }

    function addMessage(role, content, meta) {
        var wrap = document.createElement('div');
        wrap.className = 'msg ' + (role === 'user' ? 'user' : role);

        var body = document.createElement('div');
        if (role !== 'user') {
            var m = document.createElement('div');
            m.className = 'meta';
            m.textContent = meta || (role === 'agent' ? '人工客服' : '智能客服');
            body.appendChild(m);
        }
        var bubble = document.createElement('div');
        bubble.className = 'bubble';
        bubble.textContent = content;
        body.appendChild(bubble);
        wrap.appendChild(body);
        msgList.appendChild(wrap);
        scrollBottom();
        return bubble;
    }

    /* SSE 里换行被转义成了字面量 \n，这里还原 */
    function unescape(text) {
        return String(text).replace(/\\n/g, '\n');
    }

    function loadHistory() {
        fetch(CTX + '/api/chat/history?sessionId=' + sessionId)
            .then(function (r) {
                return r.json();
            })
            .then(function (res) {
                if (res.code !== 0) {
                    return;
                }
                var list = res.data.messages || [];
                if (!list.length) {
                    addMessage('assistant',
                        '你好，我是智选商城的智能客服。退换货、物流、积分、发票都可以问我；\n' +
                        '如果解决不了，点右上角「转人工」我帮你叫人工客服。');
                    return;
                }
                list.forEach(function (m) {
                    if (m.role === 'user') {
                        addMessage('user', m.content);
                    } else if (m.role === 'agent') {
                        addMessage('agent', m.content, '人工客服');
                    } else {
                        addMessage('assistant', m.content);
                    }
                });
            });
    }

    function stream(messageId) {
        var bubble = addMessage('assistant', '');
        bubble.classList.add('typing');
        var got = false;

        var es = new EventSource(CTX + '/api/stream?messageId=' + messageId);

        es.onmessage = function (e) {
            got = true;
            bubble.textContent += unescape(e.data);
            scrollBottom();
        };

        es.addEventListener('handoff', function (e) {
            addMessage('assistant', '（已为你转接人工客服：' + unescape(e.data) + '）');
        });

        es.addEventListener('done', function (e) {
            es.close();
            streaming = false;
            sendBtn.disabled = false;
            bubble.classList.remove('typing');
            if (e.data === 'error' || !got) {
                if (!bubble.textContent) {
                    bubble.textContent = '抱歉，刚才没生成出来，请重试一次。';
                }
            }
            scrollBottom();
        });

        es.onerror = function () {
            /* 连接断了（比如服务重启）：补一句话，别让气泡一直闪 */
            es.close();
            streaming = false;
            sendBtn.disabled = false;
            bubble.classList.remove('typing');
            if (!bubble.textContent) {
                bubble.textContent = '网络好像断了，请重试。';
            }
        };
    }

    function send() {
        var text = input.value.trim();
        if (!text || streaming) {
            return;
        }
        if (handoffDone) {
            addMessage('assistant', '当前会话已转人工，AI 不再回答；你发送的消息人工客服可以看到。');
            return;
        }
        input.value = '';
        addMessage('user', text);
        streaming = true;
        sendBtn.disabled = true;

        post('/api/chat/send', {message: text, sessionId: sessionId}).then(function (res) {
            if (res.code !== 0) {
                addMessage('assistant', res.msg || '发送失败');
                streaming = false;
                sendBtn.disabled = false;
                return;
            }
            sessionId = res.data.sessionId;
            if (res.data.handoff) {
                streaming = false;
                sendBtn.disabled = false;
                handoffDone = true;
                addMessage('assistant', res.data.tip || '已转接人工客服');
                return;
            }
            stream(res.data.messageId);
        }).catch(function () {
            addMessage('assistant', '请求失败，检查一下服务是否还活着。');
            streaming = false;
            sendBtn.disabled = false;
        });
    }

    sendBtn.addEventListener('click', send);

    input.addEventListener('keydown', function (e) {
        if (e.key === 'Enter' && !e.shiftKey) {
            e.preventDefault();
            send();
        }
    });

    handoffBtn.addEventListener('click', function () {
        if (!confirm('转人工后由人工客服接手，AI 会暂停回答，确定吗？')) {
            return;
        }
        post('/api/handoff/request', {sessionId: sessionId, reason: '用户点击转人工，AI 未能解决'})
            .then(function (res) {
                if (res.code !== 0) {
                    alert(res.msg || '转人工失败');
                    return;
                }
                handoffDone = true;
                addMessage('assistant', '已为你转接人工客服（工单号 ' + res.data.ticketId +
                    '），人工客服正在接入，你的消息她都能看到。');
            });
    });

    newBtn.addEventListener('click', function () {
        if (!confirm('当前会话会被结束并新建一条，历史记录里仍可查看，确定吗？')) {
            return;
        }
        post('/api/chat/reset', {}).then(function () {
            location.reload();
        });
    });

    loadHistory();
})();