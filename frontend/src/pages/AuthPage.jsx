import { useState } from 'react'
import { ArrowRight, Eye, EyeOff, LockKeyhole, Sparkles } from 'lucide-react'
import { Link, Navigate, useLocation, useNavigate } from 'react-router-dom'
import { useAuth } from '../auth/AuthContext.jsx'

export default function AuthPage({ mode }) {
  const registerMode = mode === 'register'
  const { user, busy, login, register } = useAuth()
  const navigate = useNavigate()
  const location = useLocation()
  const [showPassword, setShowPassword] = useState(false)
  const [error, setError] = useState('')
  const [fields, setFields] = useState({
    firstName: '', lastName: '', email: '', password: ''
  })

  if (user) return <Navigate to="/notes" replace />

  const update = event => {
    setError('')
    setFields(previous => ({ ...previous, [event.target.name]: event.target.value }))
  }

  async function submit(event) {
    event.preventDefault()
    setError('')
    if (registerMode && fields.password.length < 8) {
      setError('Password must contain at least 8 characters.')
      return
    }
    try {
      if (registerMode) {
        await register(fields)
      } else {
        await login({ email: fields.email, password: fields.password })
      }
      const requested = location.state?.from
      navigate(typeof requested === 'string' && requested.startsWith('/') && !requested.startsWith('//')
        ? requested : '/notes', { replace: true })
    } catch (failure) {
      const fieldMessages = Object.values(failure.details?.fieldErrors || {})
      setError(fieldMessages[0] || failure.message || 'Something went wrong. Please try again.')
    }
  }

  return (
    <div className="auth-page">
      <section className="auth-card">
        <span className="auth-icon"><LockKeyhole size={22}/></span>
        <span className="eyebrow"><Sparkles size={14}/> YOUR PERSONAL WORKSPACE</span>
        <h1>{registerMode ? 'Start with a blank page.' : 'Good to have you back.'}</h1>
        <p className="auth-subtitle">{registerMode
          ? 'Create your account and give your ideas a home.'
          : 'Sign in to pick up where your thoughts left off.'}</p>
        <form onSubmit={submit} className="auth-form">
          {registerMode && <div className="auth-name-row">
            <label>First name<input required autoComplete="given-name" name="firstName"
              maxLength={100} value={fields.firstName} onChange={update} placeholder="Your first name" /></label>
            <label>Last name<input autoComplete="family-name" name="lastName"
              maxLength={100} value={fields.lastName} onChange={update} placeholder="Your last name" /></label>
          </div>}
          <label>Email address<input required name="email" type="email" autoComplete="email"
            maxLength={254} value={fields.email} onChange={update} placeholder="you@example.com" /></label>
          <label>Password
            <span className="password-input"><input required name="password"
              type={showPassword ? 'text' : 'password'}
              minLength={registerMode ? 8 : undefined}
              maxLength={registerMode ? 72 : undefined}
              autoComplete={registerMode ? 'new-password' : 'current-password'}
              value={fields.password} onChange={update} placeholder="Enter your password" />
              <button type="button" aria-label={showPassword ? 'Hide password' : 'Show password'}
                onClick={() => setShowPassword(s => !s)}>
                {showPassword ? <EyeOff size={18} /> : <Eye size={18} />}
              </button>
            </span>
          </label>
          {error && <p role="alert" className="auth-error">{error}</p>}
          <button className="primary-button auth-submit" type="submit" disabled={busy}>
            {busy ? 'Please wait…' : registerMode ? 'Create account' : 'Sign in'}
            {!busy && <ArrowRight size={18}/>}
          </button>
        </form>
        <p className="auth-switch">{registerMode ? 'Already have an account?' : 'New to Fundoo Notes?'}{' '}
          <Link to={registerMode ? '/login' : '/register'}>
            {registerMode ? 'Sign in' : 'Create an account'}</Link></p>
        <p className="auth-note">Your session stays in this tab until you refresh or sign out.</p>
      </section>
    </div>
  )
}
