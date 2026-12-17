import axios from 'axios'
const messages={
400:'Check the fields and try again.',401:'Email or password is incorrect.',403:'You do not have permission for this action.',404:'This record could not be found.',409:'This record changed. Reload it and try again.',500:'Server error. Please try again.'
}
export function client(email,password){
const api=axios.create({baseURL:import.meta.env.VITE_API_BASE_URL||'http://localhost:8080/api',timeout:12000})
if(email){
const bytes=new TextEncoder().encode(email+':'+password)
api.defaults.headers.common.Authorization='Basic '+btoa(String.fromCharCode(...bytes))
}
api.interceptors.response.use(response=>response.data,error=>{
const {status,data}=error.response||{}
const detail=status<500 && (data?.detail || data?.error)
const message= detail || messages[status] || (status?'Request failed. Please try again.':'Cannot reach CampusResolve. Check your connection and retry.')
const failure=new Error(message)
failure.status=status
return Promise.reject(failure)
})
return api
}
export const publicApi=client()
