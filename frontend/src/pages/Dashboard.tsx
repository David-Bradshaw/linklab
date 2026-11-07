import { useState, useEffect } from 'react'
import { Link, useNavigate } from 'react-router-dom'
import { post, get } from '../api/client'

interface ShortenResponse { code: string; shortUrl: string; originalUrl: string }
interface LeaderboardEntry { code: string; clicks: number }

export default function Dashboard() {
  const [url, setUrl] = useState('')
  const [result, setResult] = useState<ShortenResponse | null>(null)
  const [error, setError] = useState('')
  const [loading, setLoading] = useState(false)
  const [leaderboard, setLeaderboard] = useState<LeaderboardEntry[]>([])
  const navigate = useNavigate()

  const username = localStorage.getItem('username') || 'User'
  const role = localStorage.getItem('role') || 'ROLE_USER'
  const isAdmin = role === 'ROLE_ADMIN'

  useEffect(() => {
    get<LeaderboardEntry[]>('/leaderboard?limit=10')
      .then(setLeaderboard)
      .catch(() => {})
  }, [result])

  function logout() {
    localStorage.clear()
    navigate('/login')
  }

  async function handleShorten(e: React.FormEvent) {
    e.preventDefault()
    setLoading(true); setError(''); setResult(null)
    try {
      const data = await post<ShortenResponse>('/links', { url })
      setResult(data)
      setUrl('')
    } catch (err: any) {
      setError(err.message || 'Failed to shorten URL')
    } finally {
      setLoading(false)
    }
  }

  return (
    <>
      <nav>
        <span className="brand">LinkLab</span>
        <span className="badge">{username}</span>
        <span className={`badge ${isAdmin ? 'admin' : ''}`}>{isAdmin ? 'Admin' : 'User'}</span>
        {isAdmin && <Link to="/admin">Admin panel</Link>}
        <button className="secondary" onClick={logout} style={{width: 'auto', marginBottom: 0}}>
          Sign out
        </button>
      </nav>

      <div className="container">
        <div className="card">
          <h2>Shorten a URL</h2>
          {error && <div className="error">{error}</div>}
          <form onSubmit={handleShorten} style={{display: 'flex', gap: 8}}>
            <input value={url} onChange={e => setUrl(e.target.value)}
              placeholder="https://example.com/long/url"
              style={{marginBottom: 0, flex: 1}} required />
            <button type="submit" disabled={loading} style={{width: 'auto', marginBottom: 0, padding: '10px 20px'}}>
              {loading ? '...' : 'Shorten'}
            </button>
          </form>

          {result && (
            <div style={{marginTop: 16, padding: 12, background: 'var(--bg)', borderRadius: 8}}>
              <div style={{display: 'flex', alignItems: 'center', gap: 8}}>
                <span className="tag">{result.shortUrl}</span>
                <button onClick={() => navigator.clipboard.writeText(result.shortUrl)}
                  style={{width: 'auto', padding: '4px 12px', marginBottom: 0, fontSize: '0.8rem'}}>
                  Copy
                </button>
              </div>
              <div style={{color: 'var(--muted)', fontSize: '0.8rem', marginTop: 4}}>
                → {result.originalUrl}
              </div>
            </div>
          )}
        </div>

        <div className="card">
          <h2>Top links</h2>
          {leaderboard.length === 0
            ? <p style={{color: 'var(--muted)', fontSize: '0.9rem'}}>No clicks yet — share some links!</p>
            : (
              <table>
                <thead><tr><th>Code</th><th>Clicks</th></tr></thead>
                <tbody>
                  {leaderboard.map(e => (
                    <tr key={e.code}>
                      <td><span className="tag">{e.code}</span></td>
                      <td>{e.clicks}</td>
                    </tr>
                  ))}
                </tbody>
              </table>
            )
          }
        </div>
      </div>
    </>
  )
}
