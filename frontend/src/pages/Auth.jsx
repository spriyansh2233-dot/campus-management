import {useState} from 'react'
import {Link,useLocation,useNavigate} from 'react-router-dom'
import {Mail,LockKeyhole,Eye,EyeOff,ArrowRight,UserRound,ShieldCheck} from 'lucide-react'
import {useAuth} from '../context/AuthContext'
import {publicApi} from '../services/api'
import {useAction} from '../hooks/useData'
import {Brand,ErrorMessage,fields} from '../components/UI'
import Campus from '../components/Campus'
export default function Auth({register,adminLogin}){
const [show,setShow]=useState(false)
const {login}=useAuth(), navigate=useNavigate(),{state}=useLocation()
const {busy,error,run}=useAction()
function submit(e){
const data=fields(e)
run(async()=>{
if(register){
if(!data.name||!data.password.trim())throw new Error('Enter a name and password.')
if(new TextEncoder().encode(data.password).length>72)throw new Error('Password must fit in 72 UTF-8 bytes.')
await publicApi.post('/students/register',data)
navigate('/login',{state:{email:data.email},replace:true})
}else await login(data.email,data.password,adminLogin?'ADMIN':undefined)
})
}
return <main className="auth">
<section className="scene"><Brand/><div className="intro"><div className="eyebrow">LNCT GROUP OF COLLEGES</div><h1>A better campus,<br/><em>together.</em></h1><p>Report campus issues, track progress and stay informed from submission to resolution.</p></div><Campus/></section>
<section className="access"><div><div className="mobileBrand"><Brand/></div>
{!register&&<div className="roleTabs" role="tablist" aria-label="Portal login type"><Link role="tab" aria-selected={!adminLogin} className={!adminLogin?'active':''} to="/login"><UserRound size={16}/>Student Login</Link><Link role="tab" aria-selected={!!adminLogin} className={adminLogin?'active':''} to="/admin/login"><ShieldCheck size={16}/>Admin Login</Link></div>}
<h1>{register?'Create an account':adminLogin?'Admin sign in':'Welcome back'}</h1>
<p>{register?'Register as a student to report campus issues.':adminLogin?'Sign in with an administrator account to manage complaints and staff.':'Sign in to your CampusResolve account.'}</p>
{state?.email&&<div role="status" className="success">Account created. Sign in to continue.</div>}
<form onSubmit={submit}>
{register&&<label>Full name<span className="entry"><UserRound/><input name="name" required pattern=".*\S.*" maxLength={120} autoComplete="name" placeholder="Your full name"/></span></label>}
<label>Email address<span className="entry"><Mail/><input name="email" required type="email" defaultValue={state?.email} maxLength={160} autoComplete="username" placeholder={adminLogin?'admin@campus.test':'you@college.edu'}/></span></label>
<label>Password<span className="entry"><LockKeyhole/><input name="password" required type={show?'text':'password'} minLength={register?8:undefined} maxLength={register?72:undefined} autoComplete={register?'new-password':'current-password'} placeholder={register?'At least 8 characters':'Enter your password'}/><button type="button" onClick={()=>setShow(!show)} aria-label={show?'Hide password':'Show password'}>{show?<EyeOff/>:<Eye/>}</button></span></label>
<ErrorMessage error={error}/>
<button className="primary" disabled={busy}>{busy?'Please wait…':register?'Create account':adminLogin?'Sign in as admin':'Sign in'}<ArrowRight/></button>
</form><p className="switch">{register?'Already registered?':adminLogin?'Are you a student?':'New to CampusResolve?'} <Link className="link" to={register||adminLogin?'/login':'/register'}>{register?'Sign in':adminLogin?'Student login':'Register as a student'}</Link></p>
</div></section></main>}
