import { useState, useEffect } from 'react'
import { useNavigate, Link } from 'react-router-dom'
import { post } from '../api/client'

interface AuthResponse { token: string; username: string; role: string; expiresIn: number }

export default function Login() {
  const [username, setUsername] = useState('')
  const [password, setPassword] = useState('')
  const [error, setError] = useState('')
  const [loading, setLoading] = useState(false)
  const navigate = useNavigate()

  // Handle OAuth2 redirect — token arrives in URL fragment
  useEffect(() => {
    const fragment = window.location.hash
    if (fragment.startsWith('#token=')) {
      const token = fragment.slice(7)
      // We don't have role from fragment — fetch it
      localStorage.setItem('token', token)
      fetch('/api/auth/me', { headers: { Authorization: `Bearer ${token}` } })
        .then(r => r.json())
        .then(data => {
          localStorage.setItem('username', data.username)
          localStorage.setItem('role', data.role || 'ROLE_USER')
          navigate('/dashboard')
        })
        .catch(() => navigate('/dashboard'))
    }
  }, [navigate])

  async function handleLogin(e: React.FormEvent) {
    e.preventDefault()
    setLoading(true); setError('')
    try {
      const data = await post<AuthResponse>('/auth/login', { username, password })
      localStorage.setItem('token', data.token)
      localStorage.setItem('username', data.username)
      localStorage.setItem('role', data.role)
      navigate('/dashboard')
    } catch (err: any) {
      setError(err.message || 'Login failed')
    } finally {
      setLoading(false)
    }
  }

  return (
    <div className="auth-wrapper">
      <div className="auth-card">
        <h1>LinkLab</h1>
        <p>Sign in to your account</p>

        {error && <div className="error">{error}</div>}

        <form onSubmit={handleLogin}>
          <input value={username} onChange={e => setUsername(e.target.value)}
            placeholder="Username" required autoFocus />
          <input type="password" value={password} onChange={e => setPassword(e.target.value)}
            placeholder="Password" required />
          <button type="submit" disabled={loading}>
            {loading ? 'Signing in...' : 'Sign in'}
          </button>
        </form>

        <div className="divider">or</div>

        <a href="/oauth2/authorization/github">
          <button type="button" className="secondary" style={{marginBottom: 16}}>
            Continue with GitHub
          </button>
        </a>

        <p style={{textAlign: 'center', fontSize: '0.875rem', color: 'var(--muted)'}}>
          No account? <Link to="/register">Register</Link>
        </p>
      </div>
    </div>
  )
}
