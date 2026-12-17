import {useState,useEffect} from 'react'
import {useAuth} from '../context/AuthContext'
export function useData(path){
const {api}=useAuth()
const [revision,setRevision]=useState(0)
const [result,setResult]=useState({})
useEffect(()=>{
if(!path)return
let active=true
function finish(value){if(active)setResult({path,revision,...value})}
api.get(path).then(data=>finish({data})).catch(error=>finish({error:error.message}))
return ()=>{active=false}
},[api,path,revision])
const current=result.path===path && result.revision===revision
return {...(current?result:{}),loading:!!path&&!current,reload:()=>setRevision(x=>x+1)}
}
export function useAction(){
const [busy,setBusy]=useState(false)
const [error,setError]=useState('')
async function run(action){
if(busy)return
setError('')
setBusy(true)
try{await action()}catch(e){setError(e.message)}finally{setBusy(false)}
}
return {error,busy,run}
}
