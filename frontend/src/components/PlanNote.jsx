// A plan's note as it is read while training: its text, and a card for each YouTube video a line of
// it links to (lib/youtube.js splitVideoNote). Nothing loads from YouTube until a card is tapped.
import { LinkCard } from './CustomMedia.jsx'
import { splitVideoNote } from '../lib/youtube.js'

export function NoteVideos({ note, mini = false }) {
  return <>{splitVideoNote(note).videos.map(v => <LinkCard key={v.url} url={v.url} title={v.title} compact mini={mini} />)}</>
}

export default function PlanNote({ note, className }) {
  const { text } = splitVideoNote(note)
  return <>{text && <div className={className}>{text}</div>}<NoteVideos note={note} /></>
}
