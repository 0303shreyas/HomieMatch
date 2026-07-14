/* ==========================================================================
   HomieMatch AI - Real-time chat (module 7)
   Talks to the raw WebSocket endpoint at /ws/chat (no STOMP/SockJS) using the
   browser's native WebSocket API. Messages are always persisted server-side
   before being echoed back to every participant's open sessions.
   ========================================================================== */

const chatAuth = requireAuth(['TENANT', 'OWNER']);
renderTopbar('chat');

const listEl = document.getElementById('conversation-list');
const messagesEl = document.getElementById('chat-messages');
const inputRow = document.getElementById('chat-input-row');
const inputEl = document.getElementById('chat-input');

let activeInterestId = new URLSearchParams(window.location.search).get('interestId') || null;
let conversations = [];
let socket = null;
let reconnectAttempts = 0;

function conversationItemHtml(c) {
  const active = c.interestId === activeInterestId;
  return `
    <div class="conversation-item ${active ? 'active' : ''}" data-id="${c.interestId}">
      <div style="display:flex; justify-content:space-between;">
        <span class="name">${escapeHtml(c.counterpartName)}</span>
        ${c.unreadCount > 0 ? `<span class="notification-dot" title="${c.unreadCount} unread"></span>` : ''}
      </div>
      <div class="preview">${escapeHtml(c.listingTitle)}</div>
      <div class="preview">${escapeHtml(c.lastMessagePreview)}</div>
    </div>`;
}

async function loadConversations(selectFirstIfNone = true) {
  try {
    conversations = await Api.get('/chat/conversations');
    if (!conversations.length) {
      listEl.innerHTML = emptyState('∅', 'No conversations yet', 'Accepted interest requests will show up here.');
      return;
    }
    listEl.innerHTML = conversations.map(conversationItemHtml).join('');
    listEl.querySelectorAll('.conversation-item').forEach((el) => {
      el.addEventListener('click', () => openConversation(el.dataset.id));
    });
    if (selectFirstIfNone && !activeInterestId) {
      openConversation(conversations[0].interestId);
    } else if (activeInterestId) {
      openConversation(activeInterestId);
    }
  } catch (err) {
    listEl.innerHTML = emptyState('!', 'Could not load conversations', err.message);
  }
}

function bubbleHtml(message) {
  const mine = message.senderId === chatAuth.userId;
  return `
    <div class="chat-bubble ${mine ? 'mine' : ''}">
      <div>${escapeHtml(message.content)}</div>
      <div class="meta">${mine ? 'You' : escapeHtml(message.senderName)} · ${timeAgo(message.sentAt)}</div>
    </div>`;
}

async function openConversation(interestId) {
  activeInterestId = interestId;
  listEl.querySelectorAll('.conversation-item').forEach((el) => {
    el.classList.toggle('active', el.dataset.id === interestId);
  });
  inputRow.style.display = 'flex';
  messagesEl.innerHTML = `<div class="skeleton skeleton-line" style="height:40px;"></div>`;
  try {
    const messages = await Api.get('/chat/conversations/' + interestId + '/messages');
    if (!messages.length) {
      messagesEl.innerHTML = emptyState('✉', 'Say hello', 'No messages yet in this conversation.');
    } else {
      messagesEl.innerHTML = messages.map(bubbleHtml).join('');
      scrollToBottom();
    }
  } catch (err) {
    messagesEl.innerHTML = emptyState('!', 'Could not load messages', err.message);
  }
}

function scrollToBottom() {
  messagesEl.scrollTop = messagesEl.scrollHeight;
}

function connectSocket() {
  const auth = Auth.get();
  if (!auth?.accessToken) return;
  socket = new WebSocket(WS_BASE + '/chat?token=' + encodeURIComponent(auth.accessToken));

  socket.addEventListener('open', () => { reconnectAttempts = 0; });

  socket.addEventListener('message', (event) => {
    const envelope = JSON.parse(event.data);
    if (envelope.type === 'error') {
      toastError(envelope.message);
      return;
    }
    if (envelope.type === 'message') {
      const message = envelope.message;
      if (message.interestId === activeInterestId) {
        if (messagesEl.querySelector('.empty-state')) messagesEl.innerHTML = '';
        messagesEl.insertAdjacentHTML('beforeend', bubbleHtml(message));
        scrollToBottom();
      }
      loadConversations(false);
    }
  });

  socket.addEventListener('close', () => {
    if (reconnectAttempts < 5) {
      reconnectAttempts += 1;
      setTimeout(connectSocket, 1500 * reconnectAttempts);
    }
  });
}

document.getElementById('chat-input-row').addEventListener('submit', (e) => {
  e.preventDefault();
  const content = inputEl.value.trim();
  if (!content || !activeInterestId) return;
  if (!socket || socket.readyState !== WebSocket.OPEN) {
    toastError('Reconnecting… please try again in a moment.');
    return;
  }
  socket.send(JSON.stringify({ interestId: activeInterestId, content }));
  inputEl.value = '';
});

loadConversations();
connectSocket();
