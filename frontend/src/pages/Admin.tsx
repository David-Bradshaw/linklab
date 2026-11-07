import { useState, useEffect } from 'react'
import { Link } from 'react-router-dom'
import { get, post } from '../api/client'

interface StatsResponse { code: string; originalUrl: string; totalClicks: number }
interface LagResponse { groupId: string; lag: number }

export default function Admin() {
  const [reindexCount, setReindexCount] = useState<number | null>(null)
  const [reindexLoading, setReindexLoading] = useState(false)
  const [reindexError, setReindexError] = useState('')

  const [statsCode, setStatsCode] = useState('')
  const [stats, setStats] = useState<StatsResponse | null>(null)
  const [statsError, setStatsError] = useState('')

  const [lag, setLag] = useState<LagResponse[]>([])
  const [lagError, setLagError] = useState('')

  const username = localStorage.getItem('username') || 'Admin'

  useEffect(() => {
    // Load consumer lag for both groups
    Promise.all([
      get<LagResponse>('/optional/kafka/lag/linklab-created-consumer'),
      get<LagResponse>('/optional/kafka/lag/linklab-clicked-consumer')
    ]).then(([a, b]) => setLag([a, b]))
      .catch(err => setLagError(err.message))
  }, [])

  async function handleReindex() {
    setReindexLoading(true); setReindexError(''); setReindexCount(null)
    try {
      const data = await post<{ reindexed: number }>('/links/reindex', {})
      setReindexCount(data.reindexed)
    } catch (err: any) {
      setReindexError(err.message || 'Reindex failed')
    } finally {
      setReindexLoading(false)
    }
  }

  async function handleStats(e: React.FormEvent) {
    e.preventDefault()
    setStatsError(''); setStats(null)
    try {
      const data = await get<StatsResponse>(`/links/${statsCode}/stats`)
      setStats(data)
    } catch (err: any) {
      setStatsError(err.message || 'Not found')
    }
  }

  return (
    <>
      <nav>
        <span className="brand">LinkLab Admin</span>
        <span style={{color: 'var(--muted)', fontSize: '0.875rem'}}>{username}</span>
        <Link to="/dashboard">Dashboard</Link>
        <button className="secondary" onClick={() => { localStorage.clear(); window.location.href = '/login' }}
          style={{width: 'auto', marginBottom: 0}}>Sign out</button>
      </nav>

      <div className="container">
        <div className="grid-2">
          {/* Consumer lag */}
          <div className="card">
            <h2>Kafka consumer lag</h2>
            {lagError
              ? <div className="error">{lagError}</div>
              : lag.length === 0
                ? <p style={{color: 'var(--muted)', fontSize: '0.9rem'}}>Loading...</p>
                : lag.map(l => (
                  <div key={l.groupId} className="stat-card">
                    <div className="number" style={{color: l.lag > 100 ? 'var(--danger)' : 'var(--success)'}}>
                      {l.lag}
                    </div>
                    <div className="label">{l.groupId}</div>
                  </div>
                ))
            }
          </div>

          {/* Link stats */}
          <div className="card">
            <h2>Link stats</h2>
            {statsError && <div className="error">{statsError}</div>}
            <form onSubmit={handleStats} style={{display: 'flex', gap: 8}}>
              <input value={statsCode} onChange={e => setStatsCode(e.target.value)}
                placeholder="Short code (e.g. abc123)"
                style={{marginBottom: 0, flex: 1}} required />
              <button type="submit" style={{width: 'auto', marginBottom: 0, padding: '10px 16px'}}>
                Lookup
              </button>
            </form>
            {stats && (
              <div style={{marginTop: 12}}>
                <div className="stat-card">
                  <div className="number">{stats.totalClicks}</div>
                  <div className="label">total clicks</div>
                </div>
                <div style={{fontSize: '0.8rem', color: 'var(--muted)', marginTop: 8, wordBreak: 'break-all'}}>
                  {stats.originalUrl}
                </div>
              </div>
            )}
          </div>
        </div>

        {/* Reindex */}
        <div className="card">
          <h2>ElasticSearch reindex</h2>
          <p style={{color: 'var(--muted)', fontSize: '0.875rem', marginBottom: 16}}>
            Rebuilds the ElasticSearch index from MySQL. Use this if search results are stale.
            This reads every link from the database — use sparingly.
          </p>
          {reindexError && <div className="error">{reindexError}</div>}
          {reindexCount !== null && (
            <div className="success">Reindexed {reindexCount} links successfully.</div>
          )}
          <button onClick={handleReindex} disabled={reindexLoading} className="danger" style={{width: 'auto'}}>
            {reindexLoading ? 'Reindexing...' : 'Trigger reindex'}
          </button>
        </div>
      </div>
    </>
  )
}
