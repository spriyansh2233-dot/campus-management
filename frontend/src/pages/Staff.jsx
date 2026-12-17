import {useState} from 'react'
import {Plus} from 'lucide-react'
import {useData,useAction} from '../hooks/useData'
import {useAuth} from '../context/AuthContext'
import {PageHeader,Load,EmptyState,ConfirmationDialog,ErrorMessage,fields} from '../components/UI'
export default function Staff(){
const {api}=useAuth(),staff=useData('/staff'),{run,error,busy}=useAction()
const [open,setOpen]=useState(false)
function submit(e){const data=fields(e);run(async()=>{await api.post('/staff',data);setOpen(false);staff.reload()})}
return <><PageHeader title="Maintenance staff" subtitle="Directory of campus maintenance contacts"><button className="primary" onClick={()=>setOpen(true)}><Plus/>Register staff</button></PageHeader>
<Load query={staff}>{items=>items.length?<div className="staffgrid">{items.map(s=><section className="panel padded" key={s.id}><span className="tile blue">{s.name[0]}</span><h2>{s.name}</h2><p>{s.department}</p>{s.email&&<a className="link" href={'mailto:'+s.email}>{s.email}</a>}</section>)}</div>:<EmptyState>No maintenance staff registered.</EmptyState>}</Load>
{open&&<ConfirmationDialog title="Register maintenance staff" busy={busy} close={()=>setOpen(false)}><form onSubmit={submit}><label>Full name<input required name="name" maxLength={120}/></label><label>Department<input required name="department" maxLength={80}/></label><label>Work email (optional)<input type="email" name="email" maxLength={160}/></label><ErrorMessage error={error}/><button className="primary" disabled={busy}>Save staff</button></form></ConfirmationDialog>}</>
}
