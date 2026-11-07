import { useState } from 'react'
import { useNavigate, Link } from 'react-router-dom'
import { post } from '../api/client'

interface AuthResponse { token: string; username: string; role: string; expiresIn: number }

export default function Register() {
  const [username, setUsername] = useState('')
  const [password, setPassword] = useState('')
  const [role, setRole] = useState('ROLE_USER')
  const [error, setError] = useState('')
  const [loading, setLoading] = useState(false)
  const navigate = useNavigate()

  async function handleRegister(e: React.FormEvent) {
    e.preventDefault()
    setLoading(true); setError('')
    try {
      const data = await post<AuthResponse>('/auth/register', { username, password, role })
      localStorage.setItem('token', data.token)
      localStorage.setItem('username', data.username)
      localStorage.setItem('role', data.role)
      navigate('/dashboard')
    } catch (err: any) {
      setError(err.message || 'Registration failed')
    } finally {
      setLoading(false)
    }
  }

  return (
    <div className="auth-wrapper">
      <div className="auth-card">
        <h1>Create account</h1>
        <p>Register for LinkLab</p>

        {error && <div className="error">{error}</div>}

        <form onSubmit={handleRegister}>
          <input value={username} onChange={e => setUsername(e.target.value)}
            placeholder="Username (min 3 chars)" required autoFocus />
          <input type="password" value={password} onChange={e => setPassword(e.target.value)}
            placeholder="Password (min 8 chars)" required />
          <select value={role} onChange={e => setRole(e.target.value)}
            style={{padding: '10px 14px', borderRadius: 8, border: '1px solid var(--border)', fontSize: '1rem', marginBottom: 12, width: '100%'}}>
            <option value="ROLE_USER">User</option>
            <option value="ROLE_ADMIN">Admin</option>
          </select>
          <button type="submit" disabled={loading}>
            {loading ? 'Creating account...' : 'Create account'}
          </button>
        </form>

        <p style={{textAlign: 'center', fontSize: '0.875rem', color: 'var(--muted)'}}>
          Already have an account? <Link to="/login">Sign in</Link>
        </p>
      </div>
    </div>
  )
}
