export default function FormError({ message }) {
  if (!message) return null
  return (
    <p role="alert" className="mb-4 rounded-[20px] bg-danger/10 px-5 py-3 text-center font-sans text-sm font-bold text-danger">
      {message}
    </p>
  )
}
