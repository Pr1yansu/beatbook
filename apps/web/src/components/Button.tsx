const looks = {
  primary: "bg-primary text-white hover:bg-primary-dark",
  quiet: "bg-quiet text-primary hover:bg-sky",
  danger: "bg-peach text-on-peach hover:brightness-95",
};

type Props = React.ComponentProps<"button"> & { look?: keyof typeof looks };

export function Button({ look = "primary", className = "", type = "button", ...props }: Props) {
  return (
    <button
      type={type}
      className={`min-h-12 rounded-full px-6 font-semibold transition-colors disabled:opacity-60 ${looks[look]} ${className}`}
      {...props}
    />
  );
}
