import React, {useState} from 'react';
import {Layers3, Eye, EyeOff} from 'lucide-react';
import {signIn} from './api';
import './signin.css';

export default function SignIn({onSuccess}) {
  const [email,setEmail] = useState('');
  const [password,setPassword] = useState('');
  const [visible,setVisible] = useState(false);
  const [error,setError] = useState('');

  async function submit(event) {
    event.preventDefault();
    try { onSuccess(await signIn(email,password)); }
    catch (err) { setError(err.message); }
  }

  return <main className="auth-page">
    <section className="auth-panel" aria-labelledby="signin-heading">
      <div className="auth-wordmark"><span className="brandmark"><Layers3 size={25}/></span>CreatorHub</div>
      <div className="auth-fields">
        <h1 id="signin-heading">Welcome back.</h1>
        <p>Sign in to your CreatorHub account.</p>
        <form onSubmit={submit} onChange={()=>setError('')}>
          <label>Username or email<input type="text" required autoComplete="username" placeholder="admin" value={email} onChange={e=>setEmail(e.target.value)}/></label>
          <label htmlFor="auth-password">Password</label>
          <div className="auth-password"><input id="auth-password" type={visible?'text':'password'} required autoComplete="current-password" value={password} onChange={e=>setPassword(e.target.value)}/>
          <button type="button" aria-label={visible?'Hide password':'Show password'} onClick={()=>setVisible(!visible)}>{visible?<EyeOff size={18}/>:<Eye size={18}/>}</button></div>
          {error&&<p role="alert" className="auth-error">{error}</p>}
          <button className="primary" type="submit">Sign in</button>
        </form>
      </div>
    </section>
    <div className="auth-art"><img src="/art/hero.svg" alt="Overlapping independent design posters"/></div>
  </main>;
}
