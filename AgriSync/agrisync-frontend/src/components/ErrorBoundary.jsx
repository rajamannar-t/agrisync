import React from 'react';

export default class ErrorBoundary extends React.Component {
  constructor(props) {
    super(props);
    this.state = { hasError: false, message: '' };
  }
  static getDerivedStateFromError(error) {
    return { hasError: true, message: error?.message || 'An unexpected interface error occurred.' };
  }
  render() {
    if (this.state.hasError) {
      return (
        <div className="min-h-screen flex items-center justify-center bg-[#FBFBF7] px-6">
          <div className="max-w-md w-full bg-white border border-[#DCE3DC] rounded-xl p-8 text-center">
            <h1 className="text-xl font-semibold text-[#14532D] mb-2">Something went wrong</h1>
            <p className="text-sm text-[#4B584E] mb-6">{this.state.message}</p>
            <button
              type="button"
              onClick={() => window.location.reload()}
              className="px-5 py-2.5 bg-[#14532D] text-white rounded-lg text-sm font-medium hover:bg-[#166534]"
            >
              Reload Page
            </button>
          </div>
        </div>
      );
    }
    return this.props.children;
  }
}
