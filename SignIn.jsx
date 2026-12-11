import React, {useState} from 'react';
import {Layers3, Eye, EyeOff} from 'lucide-react';
import {signIn, register} from './api';
import './signin.css';

export default function SignIn({onSuccess}) {
  const [mode,setMode] = useState('signin');
  const [login,setLogin] = useState('');
  const [name,setName] = useState('');
  const [username,setUsername] = useState('');
  const [email,setEmail] = useState('');
  const [role,setRole] = useState('customer');
  const [password,setPassword] = useState('');
  const [confirm,setConfirm] = useState('');
  const [visible,setVisible] = useState(false);
  const [error,setError] = useState('');
  const [busy,setBusy] = useState(false);
  const creating = mode==='register';

  function switchMode(next) {
    setMode(next); setError(''); setPassword(''); setConfirm('');
  }

  async function submit(event) {
    event.preventDefault();
    if (creating && password!==confirm) { setError('Passwords do not match.'); return; }
    setBusy(true);
    try {
      onSuccess(creating
        ? await register({name,username,email,password,role})
        : await signIn(login,password));
    } catch (err) { setError(err.message); }
    finally { setBusy(false); }
  }

  const passwordField = <>
    <label htmlFor="auth-password">Password</label>
    <div className="auth-password"><input id="auth-password" type={visible?'text':'password'} required minLength={creating?8:undefined} maxLength={72} autoComplete={creating?'new-password':'current-password'} value={password} onChange={e=>setPassword(e.target.value)}/>
    <button type="button" aria-label={visible?'Hide password':'Show password'} onClick={()=>setVisible(!visible)}>{visible?<EyeOff size={18}/>:<Eye size={18}/>}</button></div>
  </>;

  return <main className="auth-page">
    <section className="auth-panel" aria-labelledby="signin-heading">
      <div className="auth-wordmark"><span className="brandmark"><Layers3 size={25}/></span>CreatorHub</div>
      <div className="auth-fields">
        <h1 id="signin-heading">{creating?'Create account.':'Welcome back.'}</h1>
        <p>{creating?'Join CreatorHub to buy or sell digital products.':'Sign in to your CreatorHub account.'}</p>
        <form onSubmit={submit} onChange={()=>setError('')}>
          {creating?<>
            <label>Full name<input type="text" required maxLength={80} autoComplete="name" value={name} onChange={e=>setName(e.target.value)}/></label>
            <label>Username<input type="text" required minLength={3} maxLength={60} pattern="[A-Za-z0-9_.\-]+" title="Letters, numbers, dot, dash or underscore" autoComplete="username" value={username} onChange={e=>setUsername(e.target.value)}/></label>
            <label>Email<input type="email" required autoComplete="email" value={email} onChange={e=>setEmail(e.target.value)}/></label>
            <div className="auth-role" role="radiogroup" aria-label="Account type">
              {['customer','creator'].map(r=><label key={r} className={role===r?'selected':''}><input type="radio" name="role" value={r} checked={role===r} onChange={()=>setRole(r)}/>{r==='customer'?'Customer':'Creator'}</label>)}
            </div>
            {passwordField}
            <label className="auth-confirm">Confirm password<input type={visible?'text':'password'} required autoComplete="new-password" value={confirm} onChange={e=>setConfirm(e.target.value)}/></label>
          </>:<>
            <label>Username or email<input type="text" required autoComplete="username" value={login} onChange={e=>setLogin(e.target.value)}/></label>
            {passwordField}
          </>}
          {error&&<p role="alert" className="auth-error">{error}</p>}
          <button className="primary" type="submit" disabled={busy}>{creating?'Create account':'Sign in'}</button>
        </form>
        <p className="auth-switch">{creating?'Already have an account? ':'New to CreatorHub? '}
          <button type="button" onClick={()=>switchMode(creating?'signin':'register')}>{creating?'Sign in':'Create an account'}</button></p>
      </div>
    </section>
    <div className="auth-art"><img src="/art/hero.svg" alt="Overlapping independent design posters"/></div>
  </main>;
}
