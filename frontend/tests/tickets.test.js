import test from 'node:test'
import assert from 'node:assert/strict'
import {totals,nextStatus,searchTickets} from '../src/utils/tickets.js'
test('student totals count each status',()=>assert.deepEqual(totals([{status:'PENDING'},{status:'RESOLVED'}]),{total:2,pending:1,inProgress:0,resolved:1}))
test('work needs assignment and resolved tickets are closed',()=>{assert.equal(nextStatus({status:'PENDING'}),null);assert.equal(nextStatus({status:'PENDING',assignedStaff:'Sam'}),'IN_PROGRESS');assert.equal(nextStatus({status:'IN_PROGRESS'}),'RESOLVED');assert.equal(nextStatus({status:'RESOLVED'}),null)})
test('search matches trimmed case-insensitive text',()=>assert.equal(searchTickets([{location:'Lab 12'},{location:'Hall'}],' LAB ').length,1))
