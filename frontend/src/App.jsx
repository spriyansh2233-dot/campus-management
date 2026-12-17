import {Routes,Route,Navigate,Outlet} from 'react-router-dom'
import {useAuth} from './context/AuthContext'
import Portal from './layouts/Portal'
import Auth from './pages/Auth'
import Dashboard from './pages/Dashboard'
import Tickets from './pages/Tickets'
import Detail from './pages/Detail'
import Staff from './pages/Staff'
import ComplaintForm from './components/ComplaintForm'

function ProtectedRoute({role}){
const {user,admin}=useAuth()
if(!user)return <Navigate to="/login" replace/>
if(user.role!==role)return <Navigate to={admin?'/admin':'/student'} replace state={{error:'You do not have permission to open that page.'}}/>
return <Outlet/>
}
export default function App(){
const {user,admin}=useAuth()
const home=admin?'/admin':'/student'
return <Routes>
{['login','admin/login','register'].map(path=><Route key={path} path={path} element={user?<Navigate replace to={home}/>:<Auth key={path} register={path==='register'} adminLogin={path==='admin/login'}/>}/>)}
{['student','admin'].map(role=><Route key={role} element={<ProtectedRoute role={role.toUpperCase()}/>}>
<Route path={role} element={<Portal/>}>
<Route index element={<Dashboard/>}/>
<Route path="complaints" element={<Tickets/>}/>
<Route path="complaints/:id" element={<Detail/>}/>
{role==='admin'?<Route path="staff" element={<Staff/>}/>:<Route path="new" element={<ComplaintForm/>}/>}
</Route></Route>)}
<Route path="*" element={<Navigate replace to={user?home:'/login'}/>}/>
</Routes>
}
