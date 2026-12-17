import {useNavigate} from 'react-router-dom'
import {Send} from 'lucide-react'
import {useAuth} from '../context/AuthContext'
import {useData,useAction} from '../hooks/useData'
import {Load,ErrorMessage,PageHeader,fields} from './UI'
export default function ComplaintForm(){
const {api}=useAuth(),navigate=useNavigate()
const categories=useData('/categories')
const {busy,error,run}=useAction()
function submit(e){
const input=fields(e)
run(async()=>{
if(!input.location||!input.description)throw new Error('Enter a location and description.')
const result=await api.post('/complaints',{...input,categoryId:Number(input.categoryId)})
navigate('/student/complaints/'+result.id,{replace:true,state:{notice:'Complaint submitted · '+result.ticketCode}})
})
}
return <><PageHeader title="New complaint" subtitle="Tell us what happened and where to find the issue."/>
<Load query={categories}>{items=><form className="panel padded narrow" onSubmit={submit}>
<label>Category<select name="categoryId" required defaultValue=""><option value="" disabled>Choose a category</option>{items.map(i=><option key={i.id} value={i.id}>{i.name}</option>)}</select></label>
<label>Location<input name="location" required maxLength={160} placeholder="Building, floor or room number"/></label>
<label>Description<textarea name="description" required rows={5} maxLength={1000} placeholder="Describe the issue in detail"/></label>
<ErrorMessage error={error}/><button className="primary" disabled={busy}><Send/>{busy?'Submitting…':'Submit complaint'}</button></form>}</Load></>
}
