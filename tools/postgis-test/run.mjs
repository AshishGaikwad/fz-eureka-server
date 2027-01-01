import {PGlite} from '@electric-sql/pglite'
import {postgis} from '@electric-sql/pglite-postgis'
import {pgcrypto} from '@electric-sql/pglite/contrib/pgcrypto'
import {PGLiteSocketServer} from '@electric-sql/pglite-socket'
import {fileURLToPath} from 'node:url'
import {spawn} from 'node:child_process'
const db = new PGlite({extensions:{postgis,pgcrypto}})
await db.waitReady
await db.exec("CREATE ROLE frnu_test LOGIN SUPERUSER")
const server = new PGLiteSocketServer({db,port:55487,host:'127.0.0.1'})
await server.start()
try {
 const p=spawn('cmd.exe',['/c','gradlew.bat','-g',fileURLToPath(new URL('../../../.gradle-local',import.meta.url)),'--offline','test','--rerun'],{cwd:fileURLToPath(new URL('../../',import.meta.url)),stdio:'inherit',env:{...process.env,FRNU_LOCAL_PG_TEST:'true'}})
 process.exitCode=(await new Promise(r=>p.on('exit',r))) ?? 1
 console.log((await db.query('select count(*) from databasechangelog')).rows)
} finally {await server.stop();await db.close()}

