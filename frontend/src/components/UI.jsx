import {useEffect,useRef} from 'react'
import {Building2,LoaderCircle,Inbox,AlertCircle,X,Clock3,CircleCheck,Timer} from 'lucide-react'
import {labels} from '../utils/tickets'
export function Brand(){return <div className="brand"><span><Building2/></span>CampusResolve</div>}
export function PageHeader({title,subtitle,children}){return <div className="pagehead"><div><h1>{title}</h1><p>{subtitle}</p></div>{children}</div>}
export function LoadingSpinner(){return <div className="center" role="status"><LoaderCircle className="animate-spin"/>Loading…</div>}
export function EmptyState({children}){return <div className="center"><Inbox size={30}/>{children}</div>}
export function ErrorMessage({error,retry}){return error?<div role="alert" className="error"><AlertCircle/>{error}{retry&&<button className="link" onClick={retry}>Retry</button>}</div>:null}
export function Load({query,children}){if(query.error)return <ErrorMessage error={query.error} retry={query.reload}/>;if(query.loading)return <LoadingSpinner/>;return children(query.data)}
export function StatusBadge({status}){const Icon={PENDING:Clock3,IN_PROGRESS:Timer,RESOLVED:CircleCheck}[status];return <span className={'badge '+status}><Icon size={14}/>{labels[status]}</span>}
export function StatsCard({icon:Icon,label,value,color}){return <div className="panel stat"><span className={'tile '+color}><Icon/></span><div><p>{label}</p><strong>{value}</strong></div></div>}
export function ConfirmationDialog({title,close,children,busy}){
const ref=useRef()
useEffect(()=>{const dialog=ref.current;dialog.showModal();return ()=>dialog.close()},[])
return <dialog ref={ref} onCancel={e=>{e.preventDefault();if(!busy)close()}} aria-labelledby="dialog-title"><div className="row"><h2 id="dialog-title">{title}</h2><button disabled={busy} aria-label="Close" onClick={close}><X/></button></div>{children}</dialog>
}
export function fields(event){event.preventDefault();return Object.fromEntries([...new FormData(event.currentTarget)].map(([k,v])=>[k,k==='password'?v:v.trim()]))}
