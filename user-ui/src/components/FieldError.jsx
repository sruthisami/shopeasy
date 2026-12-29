export default function FieldError({ errors, name }) {
  return errors?.[name] ? <small className="field-error">{errors[name]}</small> : null
}
