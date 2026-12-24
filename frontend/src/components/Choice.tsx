export function Choice<T extends string>({ legend, name, options, labels, value, onChange }: {
  legend: string; name: string; options: T[]; labels: Record<T, string>; value: T; onChange: (value: T) => void
}) {
  return (
    <fieldset className="field">
      <legend>{legend}</legend>
      <div className="segments">
        {options.map((option) => (
          <label key={option}>
            <input type="radio" name={name} value={option} checked={value === option} onChange={() => onChange(option)} />
            <span>{labels[option]}</span>
          </label>
        ))}
      </div>
    </fieldset>
  )
}
