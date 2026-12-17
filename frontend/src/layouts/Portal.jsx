import {NavLink,Outlet,useLocation} from 'react-router-dom'
import {useState} from 'react'
import {LayoutDashboard,ClipboardList,UsersRound,LogOut,PlusCircle,Menu,X} from 'lucide-react'
import {useAuth} from '../context/AuthContext'
import {Brand,ErrorMessage} from '../components/UI'
function Sidebar({open,close}){
const {admin,logout}=useAuth()
const links=[['','Dashboard',LayoutDashboard],['complaints',admin?'Complaints':'My complaints',ClipboardList],admin?['staff','Maintenance staff',UsersRound]:['new','New complaint',PlusCircle]]
return <>{open&&<button className="overlay" onClick={close} aria-label="Dismiss menu"/>}
<aside className={open?'open':''}><div className="row"><Brand/><button className="mobile" aria-label="Close menu" onClick={close}><X/></button></div>
<nav>{links.map(([path,label,Icon])=><NavLink key={path} to={path||'.'} end={!path} onClick={close}><Icon/>{label}</NavLink>)}</nav>
<button className="logout" onClick={logout}><LogOut/>Sign out</button></aside></>}
function Navbar({open}){const {user,admin}=useAuth()
return <header><button className="mobile" aria-label="Open menu" onClick={open}><Menu/></button><strong>{admin?'Admin':'Student'} portal</strong><div className="profile"><span>{user.name}</span><b>{user.name[0].toUpperCase()}</b></div></header>}
export default function Portal(){
const [open,setOpen]=useState(false)
const location=useLocation()
return <div className="portal" onKeyDown={e=>{if(e.key==='Escape')setOpen(false)}}><Sidebar open={open} close={()=>setOpen(false)}/><div className="workspace"><Navbar open={()=>setOpen(true)}/><main key={location.pathname}><ErrorMessage error={location.state?.error}/><Outlet/></main></div></div>}
