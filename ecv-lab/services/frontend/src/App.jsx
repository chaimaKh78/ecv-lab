import { useCallback, useEffect, useState } from 'react'
import { api, setUnauthorizedHandler } from './api.js'

const when = (iso) => new Date(iso).toLocaleString()

export default function App() {
  const [session, setSession] = useState(() => JSON.parse(localStorage.getItem('session') || 'null'))
  const [tab, setTab] = useState('feed')
  const [chatWith, setChatWith] = useState(null)
  const [viewUser, setViewUser] = useState(null)

  const logout = useCallback(() => {
    api('/auth/logout', { method: 'POST' }).catch(() => {})
    localStorage.removeItem('token')
    localStorage.removeItem('session')
    setSession(null)
  }, [])
  useEffect(() => setUnauthorizedHandler(logout), [logout])

  if (!session) return <AuthScreen onLogin={setSession} />

  const openChat = (user) => { setChatWith(user); setTab('messages') }
  const openProfile = (id) => { setViewUser(id); setTab('profile') }

  return (
    <div className="app">
      <header>
        <h1>ECV Social</h1>
        <nav>
          {['feed', 'people', 'messages', 'me'].map((t) => (
            <button key={t} className={tab === t ? 'active' : ''} onClick={() => setTab(t)}>
              {{ feed: 'Feed', people: 'People', messages: 'Messages', me: 'My profile' }[t]}
            </button>
          ))}
        </nav>
        <span className="who">@{session.username} <button onClick={logout}>Log out</button></span>
      </header>
      <main>
        {tab === 'feed' && <Feed me={session} onOpenProfile={openProfile} />}
        {tab === 'people' && <People me={session} onOpenProfile={openProfile} onChat={openChat} />}
        {tab === 'profile' && <Profile userId={viewUser} me={session} onChat={openChat} />}
        {tab === 'messages' && <Messages me={session} initial={chatWith} />}
        {tab === 'me' && <MyProfile me={session} />}
      </main>
    </div>
  )
}

function AuthScreen({ onLogin }) {
  const [mode, setMode] = useState('login')
  const [form, setForm] = useState({ username: '', password: '', displayName: '' })
  const [error, setError] = useState('')
  const set = (k) => (e) => setForm({ ...form, [k]: e.target.value })

  const submit = async (e) => {
    e.preventDefault()
    setError('')
    try {
      const res = await api(`/auth/${mode}`, { method: 'POST', body: form })
      localStorage.setItem('token', res.token)
      const session = { userId: res.userId, username: res.username }
      localStorage.setItem('session', JSON.stringify(session))
      onLogin(session)
    } catch (err) {
      setError(err.message)
    }
  }

  return (
    <form className="card auth" onSubmit={submit}>
      <h1>ECV Social</h1>
      <p className="muted">{mode === 'login' ? 'Log in to continue' : 'Create an account'}</p>
      <input placeholder="username" value={form.username} onChange={set('username')} required />
      {mode === 'register' && <input placeholder="display name" value={form.displayName} onChange={set('displayName')} required />}
      <input type="password" placeholder="password (min. 6 characters)" value={form.password} onChange={set('password')} required />
      {error && <p className="error">{error}</p>}
      <button type="submit">{mode === 'login' ? 'Log in' : 'Register'}</button>
      <button type="button" className="link" onClick={() => setMode(mode === 'login' ? 'register' : 'login')}>
        {mode === 'login' ? 'No account? Register' : 'Have an account? Log in'}
      </button>
    </form>
  )
}

function PostCard({ post, me, onChange, onOpenProfile }) {
  const like = async () => onChange(await api(`/api/posts/${post.id}/like`, { method: 'POST' }))
  const remove = async () => { await api(`/api/posts/${post.id}`, { method: 'DELETE' }); onChange(null, post.id) }
  return (
    <div className="card post">
      <div className="meta">
        <button className="link" onClick={() => onOpenProfile?.(post.authorId)}>@{post.authorName}</button>
        <span className="muted">{when(post.createdAt)}</span>
      </div>
      <p>{post.content}</p>
      <div className="actions">
        <button className={post.likedByMe ? 'liked' : ''} onClick={like}>♥ {post.likes}</button>
        {post.authorId === me.userId && <button onClick={remove}>Delete</button>}
      </div>
    </div>
  )
}

function usePosts(query) {
  const [posts, setPosts] = useState([])
  const [error, setError] = useState('')
  const load = useCallback(() => api(`/api/posts${query}`).then(setPosts).catch((e) => setError(e.message)), [query])
  useEffect(() => { load() }, [load])
  const update = (changed, deletedId) =>
    setPosts((ps) => (deletedId ? ps.filter((p) => p.id !== deletedId) : ps.map((p) => (p.id === changed.id ? changed : p))))
  return { posts, setPosts, update, error, load }
}

function Feed({ me, onOpenProfile }) {
  const { posts, setPosts, update, error } = usePosts('')
  const [text, setText] = useState('')
  const publish = async (e) => {
    e.preventDefault()
    const post = await api('/api/posts', { method: 'POST', body: { content: text } })
    setPosts([post, ...posts])
    setText('')
  }
  return (
    <>
      <form className="card" onSubmit={publish}>
        <textarea placeholder="What's new?" value={text} onChange={(e) => setText(e.target.value)} maxLength={1000} required />
        <button type="submit">Post</button>
      </form>
      {error && <p className="error">{error}</p>}
      {posts.length === 0 && <p className="muted">No posts yet. Be the first!</p>}
      {posts.map((p) => <PostCard key={p.id} post={p} me={me} onChange={update} onOpenProfile={onOpenProfile} />)}
    </>
  )
}

function People({ me, onOpenProfile, onChat }) {
  const [users, setUsers] = useState([])
  useEffect(() => { api('/api/users').then(setUsers) }, [])
  return (
    <>
      {users.map((u) => (
        <div key={u.id} className="card row">
          <div>
            <strong>{u.displayName}</strong> <span className="muted">@{u.username}</span>
            {u.bio && <p className="muted">{u.bio}</p>}
          </div>
          <div className="actions">
            <button onClick={() => onOpenProfile(u.id)}>Profile</button>
            {u.id !== me.userId && <button onClick={() => onChat(u)}>Message</button>}
          </div>
        </div>
      ))}
    </>
  )
}

// Uses the gateway's aggregation endpoint: user + posts in one call
function Profile({ userId, me, onChat }) {
  const [data, setData] = useState(null)
  const [error, setError] = useState('')
  useEffect(() => { api(`/api/profile/${userId}`).then(setData).catch((e) => setError(e.message)) }, [userId])
  if (error) return <p className="error">{error}</p>
  if (!data) return <p className="muted">Loading…</p>
  const update = (changed, deletedId) => setData({
    ...data,
    posts: deletedId ? data.posts.filter((p) => p.id !== deletedId) : data.posts.map((p) => (p.id === changed.id ? changed : p)),
  })
  return (
    <>
      <div className="card">
        <h2>{data.user.displayName} <span className="muted">@{data.user.username}</span></h2>
        {data.user.bio && <p>{data.user.bio}</p>}
        <p className="muted">{data.postCount} posts · {data.totalLikes} likes received</p>
        {data.user.id !== me.userId && <button onClick={() => onChat(data.user)}>Send a message</button>}
      </div>
      {data.posts.map((p) => <PostCard key={p.id} post={p} me={me} onChange={update} />)}
    </>
  )
}

function Messages({ me, initial }) {
  const [users, setUsers] = useState([])
  const [other, setOther] = useState(initial)
  const [conversation, setConversation] = useState([])
  const [text, setText] = useState('')

  useEffect(() => { api('/api/users').then((us) => setUsers(us.filter((u) => u.id !== me.userId))) }, [me.userId])
  const load = useCallback(() => {
    if (other) api(`/api/messages/conversations/${other.id}`).then(setConversation)
  }, [other])
  useEffect(() => {
    load()
    const timer = setInterval(load, 5000) // simple polling for new messages
    return () => clearInterval(timer)
  }, [load])

  const send = async (e) => {
    e.preventDefault()
    await api('/api/messages', { method: 'POST', body: { toUserId: other.id, content: text } })
    setText('')
    load()
  }

  return (
    <div className="messages">
      <aside className="card">
        {users.map((u) => (
          <button key={u.id} className={other?.id === u.id ? 'active' : ''} onClick={() => setOther(u)}>
            {u.displayName}
          </button>
        ))}
      </aside>
      <section className="card">
        {!other && <p className="muted">Choose someone to chat with.</p>}
        {other && (
          <>
            <h3>Chat with {other.displayName}</h3>
            <div className="conversation">
              {conversation.map((m) => (
                <div key={m.id} className={m.fromUserId === me.userId ? 'bubble mine' : 'bubble'}>
                  {m.content}<small>{when(m.sentAt)}</small>
                </div>
              ))}
            </div>
            <form className="row" onSubmit={send}>
              <input value={text} onChange={(e) => setText(e.target.value)} placeholder="Type a message" required />
              <button type="submit">Send</button>
            </form>
          </>
        )}
      </section>
    </div>
  )
}

function MyProfile({ me }) {
  const [form, setForm] = useState(null)
  const [saved, setSaved] = useState('')
  useEffect(() => { api(`/api/users/${me.userId}`).then((u) => setForm({ displayName: u.displayName, bio: u.bio || '' })) }, [me.userId])
  if (!form) return <p className="muted">Loading…</p>
  const save = async (e) => {
    e.preventDefault()
    await api('/api/users/me', { method: 'PUT', body: form })
    setSaved('Saved ✓')
  }
  return (
    <form className="card" onSubmit={save}>
      <h2>My profile</h2>
      <label>Display name<input value={form.displayName} onChange={(e) => setForm({ ...form, displayName: e.target.value })} required /></label>
      <label>Bio<textarea value={form.bio} onChange={(e) => setForm({ ...form, bio: e.target.value })} maxLength={500} /></label>
      <button type="submit">Save</button> <span className="muted">{saved}</span>
    </form>
  )
}
