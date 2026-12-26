import { Button as MuiButton } from "@mui/material";

export const Button = ({
  type,
  form,
  loading,
  children,
  onClick,
  variant = "text",
  size = "medium",
  disabled,
  className = "",
  startIcon,
  style,
  sx,
  component,
}) => {

  return (
    <MuiButton
      type={type}
      form={form}
      onClick={onClick}
      disabled={disabled}
      size={size}
      variant={
        variant
      }
      loading={loading}
      startIcon={startIcon}
      className={`${className} normal-case`}
      style={style}
      sx={sx}
      component={component}
    >
      {children}
    </MuiButton>
  );
};
