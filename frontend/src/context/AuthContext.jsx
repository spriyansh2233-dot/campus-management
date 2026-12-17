import {createContext,useContext,useState} from 'react'
import {client} from '../services/api'
const AuthContext=createContext(null)
export const useAuth=()=>useContext(AuthContext)
export function AuthProvider({children}){
const [session,setSession]=useState(null)
async function login(email,password,requiredRole){
const api=client(email,password)
const user=await api.get('/auth/me')
if(!['STUDENT','ADMIN'].includes(user.role))throw new Error('Unknown account role.')
if(requiredRole&&user.role!==requiredRole)throw new Error('This account does not have administrator access.')
api.interceptors.response.use(undefined,error=>{
if(error.status===401)setSession(current=>current?.api===api?null:current)
return Promise.reject(error)
})
setSession({api,user})
}
return <AuthContext.Provider value={{...session,admin:session?.user.role==='ADMIN',login,logout:()=>setSession(null)}}>{children}</AuthContext.Provider>
}
