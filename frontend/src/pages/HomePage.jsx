import { ArrowRight, CheckCircle2, Layers3, Sparkles, WandSparkles } from 'lucide-react'
import { Link } from 'react-router-dom'

export default function HomePage() {
  return (
    <div className="home-page">
      <div className="eyebrow"><Sparkles size={15} /> A LITTLE SPACE FOR BIG IDEAS</div>
      <h1>Make room for<br /><span>what matters.</span></h1>
      <p className="lead">Capture ideas, organize plans, and find a little clarity in the everyday.</p>
      <div className="home-actions">
        <Link className="primary-button" to="/register">Start taking notes <ArrowRight size={18} /></Link>
        <span className="release-note">Secure sign-in available · UC23</span>
      </div>
      <section className="feature-grid" aria-label="Upcoming features">
        <article className="feature-card yellow">
          <div className="feature-icon"><WandSparkles size={23} /></div>
          <span className="feature-no">01 / CAPTURE</span>
          <h2>Thoughts, beautifully kept.</h2>
          <p>A simple place for ideas and everyday notes.</p>
          <span className="feature-foot">Notes workspace coming in UC24 <ArrowRight size={16} /></span>
        </article>
        <article className="feature-card lilac">
          <div className="feature-icon"><Layers3 size={23} /></div>
          <span className="feature-no">02 / ORGANIZE</span>
          <h2>A little more organized.</h2>
          <p>Labels, reminders, and smart ways to stay on top.</p>
          <span className="feature-foot">Organization tools coming in UC25 <ArrowRight size={16} /></span>
        </article>
        <article className="feature-card mint">
          <div className="feature-icon"><CheckCircle2 size={23} /></div>
          <span className="feature-no">03 / PROTECT</span>
          <h2>Your space. Your notes.</h2>
          <p>Personal access with secure sign-in and account management.</p>
          <span className="feature-foot">Create an account to get started <ArrowRight size={16} /></span>
        </article>
      </section>
    </div>
  )
}
